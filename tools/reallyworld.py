"""ReallyWorld | mcdev.su. Python 3.10+, local start/stop and immutable pack delivery."""
from pathlib import Path
from datetime import datetime, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.request import Request, urlopen
import argparse, hashlib, hmac, json, os, re, secrets, signal, socket, subprocess, sys, threading, uuid

ROOT = Path(__file__).resolve().parents[1]
STATE = Path('/tmp/mcdev-control') if os.environ.get('MCDEV_CONTAINER') == '1' and Path('/.dockerenv').is_file() else ROOT / '.runtime'

def now(): return datetime.now(timezone.utc).isoformat()

def write_json(path, value):
    temp = path.with_suffix('.tmp')
    with temp.open('w', encoding='utf8') as stream:
        json.dump(value, stream, ensure_ascii=False, indent=2)
    temp.replace(path)

def settings():
    values = {}
    for line in (ROOT / 'REALLYWORLD.env').read_text('utf-8-sig').splitlines():
        line = line.strip()
        if not line or line.startswith('#'): continue
        key, sep, value = line.partition('=')
        if not sep or key in values: raise ValueError('Invalid or duplicate setting: ' + key)
        values[key] = value.strip()
    if set(values) != {'PACK_HOST', 'MC_PORT', 'PACK_PORT', 'BIND_IP', 'MEMORY_MB', 'ACCEPT_EULA'}:
        raise ValueError('Use the six documented settings in REALLYWORLD.env')
    if not re.fullmatch(r'[A-Za-z0-9](?:[A-Za-z0-9.-]{0,251}[A-Za-z0-9])?', values['PACK_HOST']):
        raise ValueError('PACK_HOST must be an IPv4 address or DNS name, without a scheme or port')
    if values['BIND_IP'] not in {'127.0.0.1', '0.0.0.0'}: raise ValueError('Invalid BIND_IP')
    for key in ['MC_PORT', 'PACK_PORT', 'MEMORY_MB']:
        if not values[key].isdigit(): raise ValueError('Invalid numeric setting: ' + key)
        values[key] = int(values[key])
    if any(not 1024 <= values[k] <= 65535 for k in ['MC_PORT', 'PACK_PORT']) or values['MC_PORT'] == values['PACK_PORT']:
        raise ValueError('Choose different unprivileged TCP ports')
    if not 3072 <= values['MEMORY_MB'] <= 16384: raise ValueError('MEMORY_MB must be 3072..16384')
    if values['ACCEPT_EULA'] not in {'true', 'false'}: raise ValueError('ACCEPT_EULA must be true or false')
    if os.environ.get('MCDEV_CONTAINER')=='1':
        if not Path('/.dockerenv').is_file():raise RuntimeError('MCDEV_CONTAINER requires Docker')
        values['BIND_IP']='0.0.0.0'
    return values

def java_path():
    from mcdev_runtime import resolve_java
    return resolve_java(ROOT, 21)


def resource_pack():
    meta = json.loads((ROOT / 'resourcepacks/pack.json').read_text('utf8'))
    if not re.fullmatch(r'reallyworld-[a-f0-9]{12}\.zip', meta['file']): raise ValueError('Invalid pack filename')
    path = ROOT / 'resourcepacks' / meta['file']
    if path.is_symlink(): raise ValueError('Pack symlinks are not supported')
    blob = path.read_bytes()
    if hashlib.sha256(blob).hexdigest() != meta['sha256'] or hashlib.sha1(blob).hexdigest() != meta['sha1']:
        raise ValueError('Resource pack differs from pack.json; restore the supplied files')
    return path, meta

def configure(values, meta):
    path = ROOT / 'server.properties'; text = path.read_text('utf8')
    changes = {'server-port': values['MC_PORT'], 'server-ip': '' if values['BIND_IP'] == '0.0.0.0' else values['BIND_IP'],
               'online-mode': 'false', 'enforce-secure-profile': 'false', 'enable-rcon': 'false', 'enable-query': 'false',
               'resource-pack': 'http://' + values['PACK_HOST'] + ':' + str(values['PACK_PORT']) + '/' + meta['file'],
               'resource-pack-sha1': meta['sha1'], 'resource-pack-id': str(uuid.uuid5(uuid.NAMESPACE_URL, meta['sha1']))}
    for key, value in changes.items():
        pattern = r'(?m)^' + re.escape(key) + r'=.*$'
        if len(re.findall(pattern, text)) != 1: raise ValueError('Missing or duplicate server property: ' + key)
        text = re.sub(pattern, lambda _: key + '=' + str(value), text)
    path.write_text(text, encoding='utf8')
    (ROOT / 'eula.txt').write_text('# Accepted by this installation owner in REALLYWORLD.env\neula=true\n', encoding='utf8')

class LimitedServer(ThreadingHTTPServer):
    daemon_threads = True
    request_queue_size = 16
    def __init__(self, *args):
        self.slots = threading.BoundedSemaphore(16)
        super().__init__(*args)
    def process_request(self, request, address):
        if not self.slots.acquire(blocking=False): self.shutdown_request(request); return
        request.settimeout(10)
        try: super().process_request(request, address)
        except BaseException: self.slots.release(); raise
    def process_request_thread(self, request, address):
        try: super().process_request_thread(request, address)
        finally: self.slots.release()

def stop():
    path = STATE / 'control.json'
    if not path.is_file(): raise RuntimeError('No active ReallyWorld controller in this folder')
    data = json.loads(path.read_text('utf8'))
    if data['root'] != str(ROOT) or not isinstance(data['port'], int) or not 1024 <= data['port'] <= 65535:
        raise RuntimeError('Invalid local control record')
    if not re.fullmatch(r'[a-f0-9]{64}', data['token']): raise RuntimeError('Invalid control token')
    request = Request('http://127.0.0.1:' + str(data['port']) + '/stop', data=b'',
                      headers={'Authorization': 'Bearer ' + data['token']}, method='POST')
    with urlopen(request, timeout=5) as response:
        if response.status != 202: raise RuntimeError('Stop request was not accepted')
    print('Stop requested. Wait for all worlds to be saved and the server process to exit.')

def start(check=False):
    values = settings(); java = java_path(); pack, meta = resource_pack()
    if check:
        print(json.dumps({'root': str(ROOT), 'java': str(java), 'settings': values,
                          'offline_mode': True, 'rcon': False, 'pack_sha256': meta['sha256']})); return 0
    if values['ACCEPT_EULA'] != 'true':
        raise RuntimeError('Read https://www.minecraft.net/eula and set ACCEPT_EULA=true in REALLYWORLD.env if you agree')
    STATE.mkdir(mode=0o700, exist_ok=True)
    if STATE.is_symlink(): raise RuntimeError('Runtime directory must not be a symlink')
    if os.name == 'nt':
        owner = subprocess.check_output(['whoami'], text=True).strip()
        subprocess.run(['icacls', str(STATE), '/inheritance:r', '/grant:r', owner + ':(OI)(CI)F', '*S-1-5-18:(OI)(CI)F'],
                       check=True, stdout=subprocess.DEVNULL)
    else: STATE.chmod(0o700)
    lock = STATE / 'server.lock'; run_id = secrets.token_hex(16)
    try: fd = os.open(lock, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    except FileExistsError: raise RuntimeError('An active or interrupted start is recorded; inspect .runtime/server.lock before retrying')
    with os.fdopen(fd, 'w') as stream: json.dump({'run_id': run_id, 'pid': os.getpid(), 'root': str(ROOT)}, stream)
    process = None; servers = []; guard = threading.Lock(); stopping = threading.Event()
    record = {'run_id': run_id, 'started_at': now(), 'root': str(ROOT), 'controller_pid': os.getpid()}
    def request_stop():
        with guard:
            if stopping.is_set(): return
            stopping.set()
            if process and process.poll() is None:
                try: process.stdin.write('stop\n'); process.stdin.flush()
                except (BrokenPipeError, OSError): pass
    try:
        for port in [values['MC_PORT'], values['PACK_PORT']]:
            with socket.socket() as sock: sock.bind((values['BIND_IP'], port))
        token = secrets.token_hex(32)
        class Control(BaseHTTPRequestHandler):
            def log_message(self, *args): pass
            def do_POST(self):
                if self.path != '/stop' or 'Origin' in self.headers or not hmac.compare_digest(self.headers.get('Authorization', ''), 'Bearer ' + token):
                    self.send_error(403); return
                if self.headers.get('Content-Length', '0') != '0' or 'Transfer-Encoding' in self.headers:
                    self.send_error(400); return
                request_stop(); self.send_response(202); self.end_headers()
        class Pack(BaseHTTPRequestHandler):
            def log_message(self, *args): pass
            def do_HEAD(self): self.send_pack(False)
            def do_GET(self): self.send_pack(True)
            def send_pack(self, body):
                if self.path != '/' + meta['file']: self.send_error(404); return
                self.send_response(200); self.send_header('Content-Type', 'application/zip')
                self.send_header('Content-Length', str(pack.stat().st_size)); self.send_header('Cache-Control', 'public, max-age=31536000, immutable')
                self.send_header('X-Content-Type-Options', 'nosniff'); self.end_headers()
                if body:
                    with pack.open('rb') as stream:
                        while block := stream.read(64 * 1024): self.wfile.write(block)
        control = LimitedServer(('127.0.0.1', 0), Control)
        servers.append((control, False))
        download = LimitedServer((values['BIND_IP'], values['PACK_PORT']), Pack)
        servers.append((download, False))
        configure(values, meta)
        args = [str(java), '-Xms1G', '-Xmx' + str(values['MEMORY_MB']) + 'M', '-XX:+UseG1GC',
                '-Dfile.encoding=UTF-8', '-Dterminal.jline=false', '-Dterminal.ansi=false', '-jar', 'server.jar', 'nogui']
        process = subprocess.Popen(args, cwd=ROOT, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                   text=True, encoding='utf8', errors='replace', bufsize=1,
                                   creationflags=subprocess.CREATE_NO_WINDOW if os.name == 'nt' else 0)
        record.update(java_pid=process.pid, memory_mb=values['MEMORY_MB'], pack_sha256=meta['sha256'],
                      core_sha256=hashlib.sha256((ROOT/'server.jar').read_bytes()).hexdigest())
        write_json(STATE/'last-run.json', record)
        write_json(STATE/'control.json', {'root': str(ROOT), 'port': control.server_port, 'token': token, 'run_id': run_id})
        for index, (server, _) in enumerate(servers):
            threading.Thread(target=server.serve_forever, daemon=True).start(); servers[index] = (server, True)
        def console():
            try:
                for line in sys.stdin:
                    if line.strip().lower() == 'stop': request_stop(); return
                    with guard:
                        if not stopping.is_set() and process.poll() is None: process.stdin.write(line); process.stdin.flush()
            except (BrokenPipeError, OSError): pass
        threading.Thread(target=console, daemon=True).start()
        for sig in [signal.SIGINT, signal.SIGTERM]: signal.signal(sig, lambda *_: request_stop())
        print('ReallyWorld | mcdev.su | offline mode | Minecraft TCP ' + str(values['MC_PORT']), flush=True)
        print('Resource pack TCP ' + str(values['PACK_PORT']) + ' | PACK_HOST=' + values['PACK_HOST'], flush=True)
        with (STATE/'launcher.log').open('w', encoding='utf8') as log:
            for line in process.stdout: log.write(line); log.flush(); print(line, end='', flush=True)
        return process.wait()
    finally:
        if process and process.poll() is None: request_stop(); print('Waiting for Java to save worlds...', flush=True); process.wait()
        for server, running in servers:
            if running: server.shutdown()
            server.server_close()
        if process:
            record.update(exit_code=process.returncode, stopped_at=now(), graceful_stop_requested=stopping.is_set())
            write_json(STATE/'last-run.json', record)
        path = STATE/'control.json'
        if path.exists() and json.loads(path.read_text())['run_id'] == run_id: path.unlink()
        if lock.exists() and json.loads(lock.read_text())['run_id'] == run_id: lock.unlink()

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__); parser.add_argument('action', choices=['start', 'stop', 'check']); args = parser.parse_args()
    try: sys.exit(start(args.action == 'check') if args.action != 'stop' else stop())
    except Exception as error: print('ReallyWorld: ' + str(error), file=sys.stderr); sys.exit(1)
