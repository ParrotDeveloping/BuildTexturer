# BuildTexturer

Minecraft 26.3 Fabric modu. Duvarlara karışık blok koymayı kolaylaştırır: sen sağ tıkla blok koydukça sıradaki blok, seçtiğin hotbar slotlarından rastgele seçilir.

- **N**: aç/kapat
- **B**: menü (slotlar, oranlar, örnek duvar)

Tuşlar Ayarlar > Kontroller > BuildTexturer altından değişir. Yalnızca istemciye kurulur, Fabric API ister.

Mod kendisi tıklamaz, blok koymaz, paket göndermez; yalnızca blok koyduktan sonra seçili slotu değiştirir. Yine de bazı sunucular bu tür modları kural olarak yasaklayabilir.

![Menü](docs/menu.png)

## Kurulum

1. Minecraft 26.3 için [Fabric Loader](https://fabricmc.net/use/) ve [Fabric API](https://modrinth.com/mod/fabric-api) kur.
2. Jar'ı [Releases](https://github.com/ParrotDeveloping/BuildTexturer/releases/latest) sayfasından indirip `mods` klasörüne at.

## Derleme

JDK 25 gerekir: `./gradlew jar`, çıktı `build/libs` klasöründedir.

## English

Client-side Fabric mod for Minecraft 26.3 (needs Fabric API). After each block you place, the next one is picked at random from the hotbar slots you chose. **N** turns it on or off, **B** opens the menu. It never clicks, places blocks or sends packets itself, but some servers may still forbid mods like this.

## Lisans

[MIT](LICENSE)
