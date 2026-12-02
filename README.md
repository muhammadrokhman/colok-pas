# 🪨 Colok Pas 🌊

**Pemantau arus charger nggo HP sing portene wis kendor.**
Colokane miring dithik, arus mlebune mundhak-mudhun ora karuan? Aplikasi kiye sing nuntun nyong nemokaké posisi kabel sing *pas* — kaya nemokaké watu sing pas nang pinggir segara. 🐚

> Digawe khusus nggo **Infinix Hot 7 Pro (2019)**, ning teyeng dipakai nang HP Android 8 ke ndhuwur. Dudu aplikasi resmi Infinix.

`com.emrobinso.colokpas` · Kotlin · Jetpack Compose · ora ana internet · ora ana getar

---

## 🏝️ Kepriwe kabare, lur? Kiye apa?

Port micro-USB sing wis tuwa kadang kudu dicolok miring. Arus sing mlebu bisa **±200**, **±500**, **±700**, nganti **±1000 mA**, malah kadang **minus** (charger ora mlebu padahal portene nyambung). Colok Pas ngukur arus kuwe saben detik, banjur kandha nang kowen: *"Nah, kiye posisi sing bener, aja disenggol maning!"* ⚓

## 🪸 Fitur utama

| | Fitur | Keterangan |
|---|---|---|
| 🌊 | **Arus live (mA)** | Angka gedhe, warna **abang / kuning / ijo** miturut kualitas arus |
| 🐠 | **Grafik 60 detik** | Garis putus = charger lepas. Ambang "bagus" bisa digeser nang grafik |
| 🪨 | **Sesi otomatis** | Colok charger → sesi langsung mulai dhewek, ora perlu mbukak aplikasi |
| 🐚 | **Tahan colok-cabut bola-bali** | Cabut lan colok maning (< masa tenggang) tetep **siji sesi**, nomer percobaan munggah |
| 🦀 | **Debounce kontak goyang** | Colok-cabut kelewat cepet dianggep *goyang*, dudu percobaan anyar |
| ⚓ | **Overlay mini** | Angka mA gedhe + suhu luwih cilik, ngambang nang ndhuwur aplikasi liyane, **bisa digeser** |
| 🌡️ | **Suhu baterai** | Nang overlay, notifikasi, lan riwayat (tandha ⚠ yen ≥ 40°C) |
| 🏝️ | **Layar mati dhewek** | Wis **stabil**? Layar dikunci otomatis (izin administrator perangkat) |
| 🔔 | **Nada pelan** | Siji nada pas tekan ambang, loro nada pas stabil, nada peringatan pas charger mlebu-metu |
| 📜 | **Riwayat sesi** | Rata-rata, maks, suhu maks, percobaan paling apik |

## 🪨 Aturan penting: **ora ana getar** 🔒

Getaran bisa nggeser port sing wis nyambung. Dadi aplikasi kiye **ora tau nggetarake HP** — umpan balik mung warna layar, overlay, lan nada pelan. Layar ya **ora diurubake** dening aplikasi (secara bawaan); layar mung murup lewat **tombol power / volume / sensor sidik jari** nang mburi HP, miturut aturan sing kowen gunakake.

## 🌊 Cara kerjane

1. **Colok** charger → sesi mulai, **percobaan #1** dicatet.
2. 3 detik pertama (arus lagi mundhak) ora dinilai.
3. **Cabut lan colok maning** sakdurunge masa tenggang (bawaan 60 detik) → percobaan **#2, #3, …** nang sesi sing padha.
4. Arus ≥ ambang (bawaan **700 mA**) tahan 5 detik → **STABIL** 🎉 → overlay ngilang, layar mati.
5. Arus tiba pas layar mati → nada peringatan muni (layar tetep mati).
6. Charger dicabut lawas utawa baterai pinuh → sesi ditutup, mlebu **Riwayat**.

## 🐙 Cara masang

1. Bukak tab **Releases** nang repo kiye, undhuh `colokpas.apk` sing paling anyar.
2. Ijinake **pasang saka sumber ora dikenal** nang HP.
3. Pasang, bukak **Colok Pas**, banjur turuti **Setup awal** (telung izin):
   - 🪟 **Tampil di atas aplikasi lain** — nggo overlay.
   - 🔐 **Administrator perangkat** — nggo mateni layar otomatis (opsional).
   - 🔋 **Tanpa pembatasan baterai** — ben layanan ora dipateni sistem.
4. **XOS (Infinix)** kadang agresif mateni aplikasi latar. Aktifake **Autostart** lan kunci aplikasi nang layar *recent*. Panduane ana nang **Setelan → Panduan**.

## 🧂 Privasi

- **Ora ana izin INTERNET.** Kabeh data mung nang HP.
- **Ora ana izin getar.**
- Administrator perangkat mung nggo **mengunci layar** (`force-lock`), ora ana liyane.

## ⛏️ Layar mati, aplikasine kepriwe?

**Standby, dudu ketutup.** Layanan latar (foreground service) lan notifikasi tetep mlaku. Pas sesi aktif, layanan nahan *wake lock* entheng ben CPU ora turu lan pengukuran saben detik tetep jalan; dicopot pas sesi rampung. Colok-cabut tetep ketangkep lewat siaran sistem.

## 🧱 Batesan sing kudu dingerteni (jujur wae)

- **`BATTERY_PROPERTY_CURRENT_NOW` ora kabeh HP akurat.** Ana sing satuane µA, ana sing mA, ana sing tandane kebalik (mula ana mode **Otomatis / Normal / Dibalik**). Kudu dicoba langsung nang Hot 7 Pro.
- **Arus mundhak sethithik pas layar mati** (layar ora mangan daya maning). Kuwe wajar, dudu tandha kontak luwih apik.
- **Layar mung bisa dipateni** lewat izin administrator perangkat (`lockNow()`); sawise dikunci, apa volume / sidik jari bisa nangekake layar maning kuwe diatur sistem, dudu aplikasi.
- **Ketuk-nggo-tangi** (tap / double tap) iku setelan sistem Infinix, dudu aplikasi. Yen layar murup pas kesenggol, pateni nang pengaturan HP.
- Proyek kiye **sepisan dikompilasi nang GitHub Actions**, durung dites nang HP asli. Yen ana error, kabari wae. 🙏

## 🏗️ Cara nggawe (build) otomatis

Ora perlu laptop. GitHub Actions sing nggawe APK:

1. Push nang `main`, utawa **Actions → Build APK → Run workflow**.
2. Tunggu ijo, banjur APK metu nang **Releases** (`colokpas.apk`).

Stack: AGP 8.5.2 · Kotlin 2.0.21 · Compose BOM 2024.09.03 · compileSdk/targetSdk 34 · **minSdk 26** · Java 17 · Gradle 8.9.

## 🗺️ Peta berkas

```
app/src/main/java/com/emrobinso/colokpas/
├── ChargeLogic.kt     🪨 logika murni (sesi, debounce, stabil, grade) — port saka pratinjau HTML
├── ChargeService.kt   🌊 layanan latar: colok/cabut, baca arus, wake lock, notifikasi
├── Overlay.kt         ⚓ overlay mini sing bisa digeser
├── Prefs.kt / HistoryStore.kt / Monitor.kt   🐚 setelan, riwayat, keadaan nggo UI
├── Perms.kt / AdminReceiver.kt / BootReceiver.kt
└── MainActivity.kt + *Screen.kt + Onboarding.kt   🏝️ tampilan Compose
```

## 📖 Kamus cilik Tegal → Indonesia

| Tegal | Indonesia |
|---|---|
| **kepriwe** | bagaimana |
| **kabare** | kabarnya |
| **lur** | saudara / kawan |
| **nyong** | saya |
| **kowen** | kamu |
| **kiye** / **kuwe** | ini / itu |
| **nggo** | untuk |
| **ora** | tidak |
| **wis** / **durung** | sudah / belum |
| **bae** | saja |
| **teyeng** | bisa |
| **mlebu** / **metu** | masuk / keluar |
| **kendor** | longgar |
| **mundhak** / **tiba** | naik / jatuh |
| **bola-bali** | berulang-ulang |
| **dhewek** | sendiri |
| **mati** / **murup** | padam / menyala |
| **kesenggol** | tersenggol |
| **lawas** / **anyar** | lama / baru |
| **pas** | pas, tepat |

---

*Digawe nggo Infinix Hot 7 Pro, nganggo tangan, watu, lan ombak.* 🪨🌊🐚
