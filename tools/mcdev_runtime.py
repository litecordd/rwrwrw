"""mcDev runtime selection. Does not download software or change system services."""
from pathlib import Path
import os
import platform
import re
import shutil
import subprocess

def java_major(executable):
    result=subprocess.run([str(executable),'-version'],capture_output=True,text=True,timeout=15)
    match=re.search(r'(?:openjdk|java)\s+(?:version\s+)?[\"]?(\d+)[.\s\"]',result.stdout+'\n'+result.stderr)
    if result.returncode or not match:raise RuntimeError('Cannot read Java version: '+str(executable))
    return int(match[1])

def resolve_java(root, major):
    root=Path(root).resolve();system=platform.system();suffix='java.exe' if system=='Windows' else 'java'
    if system not in ('Windows','Linux','Darwin'):raise RuntimeError('Supported systems: Windows, Linux and macOS')
    explicit=os.environ.get(f'MCDEV_JAVA{major}')
    home=os.environ.get(f'JAVA{major}_HOME')
    selected=Path(explicit) if explicit else Path(home)/'bin'/suffix if home else None
    if selected is not None:
        if not selected.is_absolute():raise RuntimeError('Java settings must contain an absolute path')
        candidates=[selected]
    else:
        candidates=[]
        if system in ('Windows','Linux') and platform.machine().lower() in ('amd64','x86_64'):
            candidates.append(root/'runtime'/f'java{major}'/system.lower()/'bin'/suffix)
        if system=='Darwin':
            finder=Path('/usr/libexec/java_home')
            if finder.is_file():
                found=subprocess.run([str(finder),'-v',str(major)],capture_output=True,text=True,timeout=15)
                if found.returncode==0 and found.stdout.strip():candidates.append(Path(found.stdout.strip())/'bin/java')
        # A global development JAVA_HOME must not override the package's JVM.
        # Explicit per-major settings above still fail clearly when incorrect.
        general_home=os.environ.get('JAVA_HOME')
        if general_home and Path(general_home).is_absolute():
            candidates.append(Path(general_home)/'bin'/suffix)
        system_java=shutil.which(suffix)
        if system_java:candidates.append(Path(system_java))
    errors=[]
    for candidate in candidates:
        if not candidate.is_file():errors.append('not found: '+str(candidate));continue
        if system!='Windows' and not os.access(candidate,os.X_OK):
            candidate.chmod(candidate.stat().st_mode|0o500)
        try:
            actual=java_major(candidate)
            if actual==major:return candidate
            errors.append(f'Java {actual}: {candidate}')
        except (OSError,RuntimeError,subprocess.SubprocessError) as exc:errors.append(str(exc))
    detail='; '.join(errors)
    raise RuntimeError(f'Java {major} for {system} is required. Set JAVA{major}_HOME or MCDEV_JAVA{major}. '+detail)

def resolve_database_home(root):
    root=Path(root).resolve();system=platform.system()
    explicit=os.environ.get('MCDEV_MARIADB_HOME')
    if explicit:
        base=Path(explicit)
        if not base.is_absolute():raise RuntimeError('MCDEV_MARIADB_HOME must be an absolute path')
        candidates=[base]
    elif system=='Darwin':
        candidates=[Path(p) for p in ('/opt/homebrew/opt/mariadb@11.4','/usr/local/opt/mariadb@11.4')]
    else:candidates=[root/'runtime/mariadb'/('windows' if system=='Windows' else 'linux')]
    suffix='.exe' if system=='Windows' else ''
    for base in candidates:
        if all((base/'bin'/(name+suffix)).is_file() for name in ('mariadbd','mariadb','mariadb-admin')):
            return base
    raise RuntimeError('MariaDB runtime not found. On macOS install MariaDB 11.4 and set MCDEV_MARIADB_HOME to its installation directory.')

def database_init_script(base):
    for sub in ('scripts/mariadb-install-db','bin/mariadb-install-db'):
        path=Path(base)/sub
        if path.is_file():return path
    raise RuntimeError('mariadb-install-db is missing from the selected MariaDB runtime')
