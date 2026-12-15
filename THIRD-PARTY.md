# Сторонние компоненты

Этот комплект объединяет компоненты разных авторов. Игровое оформление mcdev.su
не заменяет их авторство и лицензии. Лицензия на комплект не выдаёт дополнительные
права на сторонний код, платные плагины, Minecraft или товарные знаки.

Оригинальные файлы LICENSE/NOTICE/COPYING внутри JAR и runtime сохранены.
Подробные пути и SHA-256 каждого плагина перечислены в `PLUGIN-MANIFEST.json`.
Встроенный файл лицензии может относиться к библиотеке внутри JAR, поэтому его
наличие само по себе не определяет лицензию всего плагина. Отсутствие файла
не означает, что компонент находится в общественном достоянии.

## Платформа

- Minecraft Java Server 1.21.4: условия Mojang/Microsoft, https://www.minecraft.net/eula
  и https://www.minecraft.net/usage-guidelines . EULA принимает владелец установки.
- Paper 1.21.4: https://papermc.io/software/paper и исходники https://github.com/PaperMC/Paper .
  Лицензии Paper и Minecraft действуют отдельно; исходники upstream не объявляются кодом mcdev.su.
- Eclipse Temurin Java 21.0.12.1+1: https://adoptium.net/temurin/releases/?version=21 .
  Тексты лицензий находятся в `runtime/java21/windows/legal/` и `runtime/java21/linux/legal/`.
  Исходный выпуск: https://github.com/adoptium/temurin21-binaries/releases/tag/jdk-21.0.12.1%2B1 .
- Python 3.14.7 для Windows: https://www.python.org/ ; LICENSE.txt сохранён в runtime.
  На Linux используется установленный владельцем Python 3.10+.

## Плагины сторонних авторов

Версии ниже прочитаны из дескрипторов поставляемых JAR. Ссылки сохранены из
метаданных компонентов; для отсутствующих ссылок используйте документацию правообладателя.
Лицензионные ключи и аккаунты не включены и этим комплектом не передаются.

В двух библиотеках LuckPerms `okhttp-3.14.9.jar` и `okhttp-3.14.9-remapped.jar`
mcdev.su изменил только OkHostnameVerifier.class: ASCII-guard перед Unicode
case-folding для CVE-2021-0341. Это локальный backport, а не официальный выпуск
Square/OkHttp. Apache License 2.0 и авторство OkHttp сохраняются.
Обоснование upstream: https://github.com/square/okhttp/pull/6741 .
Исходник преобразования и точные SHA-256: `sources/backports/`.

| Компонент | Версия | Сайт из метаданных | Notices внутри JAR |
|---|---|---|---|
| AuthMe | 6.0.1-b2770 | https://github.com/AuthMe/AuthMeReloaded | 2 |
| DecentHolograms | 2.10.1 | Не указан | 0 |
| DeluxeMenus | 1.14.1-Release | Не указан | 0 |
| Duels | 3.6.4 | https://www.spigotmc.org/resources/duels.20171/ | 2 |
| Essentials | 2.22.0 | https://essentialsx.net/ | 1 |
| EssentialsSpawn | 2.22.0 | https://essentialsx.net/ | 0 |
| FastAsyncWorldEdit | 2.15.4+d8666b3 | https://modrinth.com/plugin/fastasyncworldedit/ | 1 |
| HamsterAPI | 0.3.5 | Не указан | 0 |
| HideStream | 3.10 | Не указан | 0 |
| ImageFrame | 2026.1.4.0 | Не указан | 4 |
| LiteBans | 2.18.8 | https://www.spigotmc.org/resources/litebans.3715/ | 1 |
| LPX | 3.8.1 | Не указан | 0 |
| LuckPerms | 5.5.71 | https://luckperms.net | 1 |
| Multiverse-Core | 4.3.16 | https://dev.bukkit.org/projects/multiverse-core | 0 |
| NClans | 1.0 | Не указан | 0 |
| nSeller | 1 | Не указан | 0 |
| packetevents | 2.14.0 | Не указан | 0 |
| PlaceholderAPI | 2.12.3 | Не указан | 0 |
| PlayerPoints | 3.3.3 | https://www.spigotmc.org/resources/playerpoints.80745/ | 1 |
| ProtocolLib | 5.4.0 | Не указан | 2 |
| SkinsRestorer | 15.12.6 | https://skinsrestorer.net | 7 |
| TAB | 6.2.0 | https://github.com/NEZNAMY/TAB | 3 |
| TradeSystem | 2.6.3 | Не указан | 0 |
| Vault | 1.7.3-b131 | https://dev.bukkit.org/projects/vault | 0 |
| ViaBackwards | 5.12.0 | https://viaversion.com/backwards | 1 |
| ViaVersion | 5.12.0 | https://viaversion.com | 1 |
| voicechat | 2.6.21 | https://modrepo.de/minecraft/voicechat/overview | 0 |
| VoiceChatMute | 1.0.0 | Не указан | 0 |
| WGExtender | 1 | Не указан | 0 |
| WorldGuard | 7.0.13+82fdc65 | Не указан | 1 |
| xFAWEDupeFix | 1.0.1-SNAPSHOT | Не указан | 0 |
| ZNPCsPlus | 2.0.0 | Не указан | 0 |

## Переработанные компоненты владельца

57 плагинов с публичными именами `mc…` происходят из предоставленных владельцем
Bruh-компонентов. Владелец подтвердил права на их переработку. `mcTriton`,
`mcRWGrant` и `mcRWSmith` собираются из Java-исходников. У остальных 54 плагинов сохранена
часть нативной игровой реализации; исходники локальных загрузчиков находятся
в `sources/native-loaders/`. Эти файлы не являются полными исходниками всех плагинов.
Исходники восстановленных самостоятельных Java-компонентов находятся в `sources/`.
Внутренние ABI-имена некоторых старых классов сохранены для совместимости.

ItemsAdder в предоставленной сборке отсутствовал и в этот архив не добавлялся.
Самостоятельный ресурспак входит в `resourcepacks/`.

Условия коммерческого комплекта — `LICENSE.md`. Уведомления сторонних
правообладателей не заменены рекламной подписью mcdev.su.
