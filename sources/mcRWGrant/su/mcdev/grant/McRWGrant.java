package su.mcdev.grant;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.logging.Level;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.query.QueryOptions;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Reimplementation of the recovered grant contract; no native code or remote protection. */
public final class McRWGrant extends JavaPlugin {
    private LuckPerms permissions;
    private YamlConfiguration ledger;
    private Path ledgerPath;
    private String requiredGroup;
    private final Map<String,Integer> limits = new LinkedHashMap<>();
    private final Set<UUID> pending = new HashSet<>();
    private boolean ready;

    @Override public void onEnable() {
        try {
            saveDefaultConfig();
            permissions = LuckPermsProvider.get();
            requiredGroup = getConfig().getString("min-group", "dragon");
            if (!validGroup(requiredGroup) || permissions.getGroupManager().getGroup(requiredGroup)==null)
                throw new IllegalArgumentException("Invalid min-group");
            ConfigurationSection groups=Objects.requireNonNull(getConfig().getConfigurationSection("groups"), "Missing groups");
            for (String name:groups.getKeys(false)) {
                Group group=permissions.getGroupManager().getGroup(name);
                if (!validGroup(name)||!groups.isInt(name)||groups.getInt(name)<1||groups.getInt(name)>1000||group==null)
                    throw new IllegalArgumentException("Invalid grant group: "+name);
                // This command never grants an administrative role, even if accidentally configured.
                for (Group inherited:group.getInheritedGroups(QueryOptions.nonContextual())) checkRole(inherited);
                checkRole(group); limits.put(name,groups.getInt(name));
            }
            if(limits.isEmpty())throw new IllegalArgumentException("Empty grant whitelist");
            ledgerPath=getDataFolder().toPath().resolve("data.yml");
            if(Files.isSymbolicLink(ledgerPath))throw new IOException("Ledger symlink");
            ledger=new YamlConfiguration();
            if(Files.exists(ledgerPath))ledger.load(ledgerPath.toFile()); // Corrupt data must never silently reset quotas.
            for(String uuid:ledger.getKeys(false)) {
                UUID.fromString(uuid);ConfigurationSection roles=Objects.requireNonNull(ledger.getConfigurationSection(uuid));
                for(String group:roles.getKeys(false)) {
                    String key=uuid+"."+group+".count";
                    if(!validGroup(group)||!ledger.isInt(key)||ledger.getInt(key)<0)throw new IOException("Invalid quota record");
                }
            }
            Objects.requireNonNull(getCommand("grant")).setExecutor(this);
            getCommand("grant").setTabCompleter((sender,command,alias,args)->List.of());
            ready=true;
        } catch(Exception error) {
            getLogger().log(Level.SEVERE,"Grant disabled: configuration or quota ledger is invalid",error);
            Bukkit.getPluginManager().disablePlugin(this);
        }
    }
    private static boolean validGroup(String name){return name!=null&&name.matches("[a-z0-9_-]{1,32}");}
    private static void checkRole(Group group) {
        group.getNodes().stream().filter(node->node.getValue()).forEach(node->{
            String key=node.getKey().toLowerCase(Locale.ROOT);
            if(key.equals("*")||key.startsWith("luckperms.")||key.startsWith("bukkit.command.op")||key.startsWith("minecraft.command.op")||key.startsWith("essentials.sudo")||key.startsWith("plugman."))
                throw new IllegalArgumentException("Administrative grant role: "+group.getName());
        });
    }
    private void message(CommandSender sender,String key,String fallback) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&',getConfig().getString(key,fallback)));
    }
    private void reserve(String key,int previous) throws IOException {
        ledger.set(key,Math.addExact(previous,1));
        Path temp=ledgerPath.resolveSibling("data.yml.next");
        if(Files.isSymbolicLink(temp)) {ledger.set(key,previous);throw new IOException("Temporary ledger symlink");}
        try {
            byte[] bytes=ledger.saveToString().getBytes(StandardCharsets.UTF_8);
            try(FileChannel out=FileChannel.open(temp,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING,StandardOpenOption.WRITE)) {
                ByteBuffer buffer=ByteBuffer.wrap(bytes);while(buffer.hasRemaining())out.write(buffer);out.force(true);
            }
            Files.move(temp,ledgerPath,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } catch(IOException error) {ledger.set(key,previous);throw error;}
    }
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        if(!ready||!(sender instanceof Player player)||!sender.hasPermission("mcrwgrant.use")) {
            sender.sendMessage("mcdev.su » Выдача привилегий недоступна.");return true;
        }
        User giver=permissions.getUserManager().getUser(player.getUniqueId());
        if(giver==null||giver.getInheritedGroups(QueryOptions.nonContextual()).stream().noneMatch(g->g.getName().equals(requiredGroup))) {
            sender.sendMessage("mcdev.su » Для выдачи требуется группа "+requiredGroup+".");return true;
        }
        if(args.length!=2||!args[0].matches("[A-Za-z0-9_]{1,16}")) {message(sender,"help","&e/grant ник группа");return true;}
        String groupName=args[1].toLowerCase(Locale.ROOT);
        Integer maximum=limits.get(groupName);
        if(maximum==null) {message(sender,"cant","&cНедопустимая группа привилегий");return true;}
        Player target=Bukkit.getPlayerExact(args[0]);
        User recipient=target==null?null:permissions.getUserManager().getUser(target.getUniqueId());
        if(recipient==null) {message(sender,"cant_found","&cИгрок не найден");return true;}
        String key=player.getUniqueId()+"."+groupName+".count";int used=ledger.getInt(key,0);
        if(used>=maximum) {message(sender,"limit","&cЛимит выдачи достигнут");return true;}
        Group group=permissions.getGroupManager().getGroup(groupName);
        if(group==null)return true;
        int weight=group.getWeight().orElse(0);
        if(recipient.getInheritedGroups(QueryOptions.nonContextual()).stream().anyMatch(g->g.getName().equals(groupName)||g.getWeight().orElse(0)>weight)) {
            message(sender,"weight","&cУ игрока уже есть эта или более высокая привилегия");return true;
        }
        if(!pending.add(player.getUniqueId())) {sender.sendMessage("mcdev.su » Дождитесь завершения предыдущей выдачи.");return true;}
        try {
            // Reserve durably before changing privileges. An uncertain save never permits a free retry.
            reserve(key,used);
            if(!recipient.data().add(InheritanceNode.builder(groupName).build()).wasSuccessful())throw new IllegalStateException("Group was not added");
            permissions.getUserManager().saveUser(recipient).whenComplete((unused,error)->{
                if(!isEnabled())return;
                Bukkit.getScheduler().runTask(this,()->{
                    pending.remove(player.getUniqueId());
                    if(error!=null) {
                        getLogger().log(Level.SEVERE,"Grant persistence failed; quota remains reserved for manual reconciliation",error);
                        if(player.isOnline())player.sendMessage("mcdev.su » Сохранение выдачи не подтверждено. Обратитесь к администратору.");
                    } else if(player.isOnline())player.sendMessage("mcdev.su » Привилегия "+groupName+" выдана "+target.getName()+" ("+(used+1)+"/"+maximum+").");
                });
            });
        } catch(Exception error) {
            pending.remove(player.getUniqueId());getLogger().log(Level.SEVERE,"Grant refused after persistence error",error);
            sender.sendMessage("mcdev.su » Выдача не подтверждена. Обратитесь к администратору.");
        }
        return true;
    }
}
