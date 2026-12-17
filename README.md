# JANJI
Saya Muhammad Rian Anugrah dengan NIM 2507241 mengerjakan Tugas Masa Depan pada Mata Kuliah Desain dan Pemrograman Berorientasi Objek (DPBO) untuk keberkahan-Nya maka saya tidak melakukan kecurangan seperti yang telah dispesifikasikan. Aamiin

# Eco Island

**Eco Island** adalah game strategi (*Real-Time Strategy*) bernuansa fantasi di mana kamu bertugas melindungi kawasan pemukiman dan kawanan domba dari serangan pasukan musuh. Pertahankan domba-domba agar tidak habis terbakar sambil bertahan selama mungkin melewati gelombang (*wave*) musuh yang semakin menantang!

---

## Cuplikan Tampilan Game

### 1. Menu Utama & Papan Skor
![Menu Utama Eco Island](docs/screenshots/01-main-menu.png)

### 2. Arena Permainan (Gameplay)
![Arena Permainan Eco Island](docs/screenshots/02-gameplay.png)

### 3. Menu Jeda (Pause)
![Menu Jeda Eco Island](docs/screenshots/03-pause-menu.png)

### 4. Halaman Pengaturan (Settings)
![Pengaturan Eco Island](docs/screenshots/04-settings.png)

### 5. Panduan Karakter (Units Guide)
![Panduan Karakter Eco Island](docs/screenshots/05-units-guide.png)

### 6. Halaman Kredit (Credits)
![Kredit Eco Island](docs/screenshots/06-credits.png)

### 7. Layar Game Over
![Layar Game Over Eco Island](docs/screenshots/07-game-over.png)

---

## Cara Bermain

1. **Masukkan Username** pada halaman menu utama (atau pilih nama yang sudah ada di tabel), lalu tekan tombol **PLAY**.
2. **Spawn Pasukan** untuk menjaga pemukiman:
   - Klik tombol **Warrior** (atau tekan tombol `1`) / **seret langsung (drag & drop)** ke area yang diinginkan di peta.
   - Klik tombol **Monk** (atau tekan tombol `2`) / **seret langsung (drag & drop)** untuk membantu menyelamatkan domba.
3. **Beri Perintah**:
   - **Klik musuh** pada peta untuk mengarahkan **Warrior** menyerang.
   - **Klik domba yang terbakar** untuk mengarahkan **Monk** memadamkan api dan menyembuhkannya.
4. **Pause Permainan**:
   - Tekan tombol **SPACE** (atau ikon Pause di pojok kanan atas) kapan saja untuk menjeda permainan dan mengatur volume.

---

## Mengenal Karakter

- **Warrior (Pasukan Biru)** — Petarung jarak dekat milik Player yang menghadang dan menghabisi musuh dalam 3 kali serangan.
- **Monk (Pasukan Biru)** — Penyembuh milik Player yang bertugas memadamkan api pada domba yang terbakar.
- **TNT (Pasukan Ungu - Musuh)** — Penyerang jarak jauh yang melempar dinamit parabola untuk membakar domba.
- **Torch (Pasukan Merah - Musuh)** — Petarung jarak dekat yang memburu dan menyerang unit Player terdekat (Warrior maupun Monk).
- **Sheep (Domba)** — Hewan pemukiman yang harus dilindungi. Jika seluruh domba habis atau seluruh pasukan Player tumbang, permainan berakhir.

---

## Fitur Utama

- **Sistem Wave Dinamis**: Semakin lama kamu bertahan, gelombang musuh akan semakin cepat dan menantang.
- **Efek Hit & Slow**: Setiap unit tempur yang terkena serangan akan mengalami perlambatan gerak selama 2 detik (tidak berlaku bagi domba).
- **Papan Skor & Akumulasi Achievement**: Mencatat jumlah domba yang berhasil diselamatkan (**Fire**), musuh yang dikalahkan (**Destroyer**), serta akumulasi poin **Achievement** saat permainan mencapai Game Over.
- **Audio & Efek Suara**: Dilengkapi musik latar (*BGM*) di Menu, Settings, dan Gameplay serta efek suara pertarungan, ledakan, api, dan penyembuhan.
- **Settings, Units Guide & Credits**: Atur volume Master, BGM, dan SFX, tampilkan FPS, reset data skor, serta pelajari detail setiap karakter beserta kredit aset game.

---

## Cara Compile

Pastikan Java sudah terpasang di perangkatmu, lalu jalankan perintah berikut dari folder utama project:

```bash
javac -d bin -cp "src:lib/*" src/Main.java
```

## Cara Run

Setelah proses compile selesai, jalankan game dengan perintah berikut:

```bash
java -cp "bin:lib/*" Main
```
