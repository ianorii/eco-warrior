# Prompt Implementasi: Game Peperangan Castle vs Pemukiman

## Peran & Konteks

Kamu adalah agent yang mengimplementasikan game bertema peperangan berbasis tile/grid dengan **arsitektur MVP (Model-View-Presenter)**. Proyek ini sudah menggunakan MVP dan **asset sudah disiapkan di config**.

**Sebelum menulis kode:**
1. Telusuri struktur proyek yang ada: engine/bahasa, folder MVP, config asset, dan konvensi penamaan.
2. Ikuti konvensi yang sudah ada. Jangan mengganti engine, struktur folder, atau pola MVP.
3. Gunakan asset yang sudah ada di config. Jangan membuat asset baru. Jika ada asset yang kurang, gunakan placeholder dan catat di laporan akhir.
4. Jika sesuatu benar-benar tidak jelas dan tidak bisa disimpulkan dari proyek, ambil default yang masuk akal (lihat bagian "Keputusan Default"), jadikan nilainya configurable, lalu catat asumsinya.

---

## Ringkasan Game

Game strategi real-time berbasis skor dengan kontrol tap tile. Dua kubu bertarung di satu map. Game berlanjut terus selama pemain belum kalah. Skor bertambah selama pemain bertahan.

### Kubu 1: Musuh (dari Castle, otomatis/AI)

| Role | Tujuan | Perilaku |
|---|---|---|
| **Archer** | Menghabiskan seluruh domba di map | Memilih domba normal terdekat, menembak panah, domba menjadi *Burning* |
| **Warrior** | Membunuh seluruh character player | Memilih character player terdekat, mengejar, menyerang |

### Kubu 2: Player (dari Pemukiman, dikontrol lewat tap)

| Role | Tujuan | Perilaku |
|---|---|---|
| **Monk** | Menyembuhkan domba yang terbakar | Mendekati domba terbakar yang di-tap, lalu heal |
| **Warrior** | Membunuh character musuh | Mendekati musuh yang di-tap, lalu menyerang |

### Domba

State: `Normal → Burning → Gone`
- Terkena panah archer → `Burning` (tampilkan efek fire).
- Setelah `burnDuration` detik tanpa di-heal → `Gone` (hilang dari map).
- Jika di-heal monk saat `Burning` → kembali `Normal`, efek fire hilang, timer di-reset.
- Domba **spawn berkala** (interval dan batas maksimal di config).

### Kondisi Kalah

Pemain **kalah ketika pada satu waktu tidak ada domba tersisa di map** (jumlah domba = 0). Setelah itu tampilkan layar game over beserta skor akhir dan opsi restart.

### Combat

- Dibutuhkan **3 serangan** untuk membunuh character (berlaku untuk player maupun musuh). Implementasikan sebagai HP = 3 dengan damage 1 per serangan, atau hit counter. Keduanya harus bisa diatur lewat config.
- Serangan memiliki cooldown (configurable).

### Spawn Character

- Musuh dan player spawn **berkala** (interval configurable).
- Musuh: random **Warrior / Archer** berdasarkan persentase di config.
- Player: random **Warrior / Monk** berdasarkan persentase di config.
- Spawn point: musuh dari area Castle, player dari area Pemukiman.
- Ada batas maksimal unit per kubu (configurable) agar tidak membludak.

---

## Kontrol Input (Hanya Tap Tile)

Pemain hanya bisa menekan tile di map. Hasil tap diselesaikan oleh Presenter:

1. **Tap tile berisi domba `Burning`** → pilih monk player terdekat yang *idle* → monk bergerak mendekat → heal.
2. **Tap tile berisi character musuh** → pilih warrior player terdekat yang *idle* → warrior mengejar → serang sampai musuh mati atau target tidak valid.
3. **Tap tile lain** → diabaikan (tidak ada efek).

Jika tidak ada unit yang tersedia (semua sibuk), unit terdekat yang sedang sibuk boleh dialihkan, atau perintah diabaikan. Gunakan opsi yang lebih sederhana dan buat configurable (lihat default).

---

## Arsitektur MVP

### Model (data & state murni, tanpa dependensi engine/UI)
- `Unit`: id, faction (`Enemy`/`Player`), role (`Archer`/`Warrior`/`Monk`), hp, posisi tile, state, target saat ini, cooldown.
- `Sheep`: id, posisi tile, state (`Normal`/`Burning`/`Gone`), burnTimer.
- `GridMap`: ukuran, tile walkable/blocked, area spawn castle & pemukiman.
- `GameState`: daftar unit, daftar domba, skor, status game (`Running`/`GameOver`), timer spawn.
- `GameConfig`: seluruh angka balancing (lihat bagian Config).

### View (hanya tampilan & input, tanpa logika game)
- Render tile, sprite unit, sprite domba (dari config asset).
- Animasi: jalan, serang, efek fire pada domba, efek heal, kematian.
- UI: skor, layar game over.
- Menangkap tap → **hanya meneruskan koordinat tile ke Presenter**.
- Didefinisikan lewat interface (`IGameView`, dst.) agar Presenter bisa dites tanpa engine.

### Presenter (seluruh logika game)
Pecah menjadi service kecil agar tidak membengkak:

- `GamePresenter`: game loop/tick, orkestrasi, cek kondisi kalah, update skor.
- `InputResolver`: ubah tap tile menjadi perintah (heal / serang / abaikan).
- `EnemyAI`: keputusan target archer & warrior musuh.
- `PathfindingService`: A* pada grid (4 arah atau 8 arah, ikuti desain grid).
- `CombatResolver`: serangan, damage, kematian, panah → domba.
- `Spawner`: spawn unit musuh/player dan domba berdasarkan interval + persentase.
- `ScoreService`: perhitungan skor.

**Aturan:** View tidak boleh berisi logika game. Model tidak boleh tahu tentang View. Presenter menjadi satu-satunya jembatan.

---

## State Machine Unit

```
Idle → MoveToTarget → Attack/Heal (dengan cooldown) → Idle
                   ↘ Dead
```

- **Validasi target setiap tick.** Target bisa hilang (domba `Gone`), sudah sembuh, atau sudah mati oleh unit lain. Jika tidak valid → kembali `Idle` dan cari target baru (untuk AI) atau tunggu perintah (untuk player).
- Hitung ulang path jika target berpindah tile.
- Jangan biarkan dua unit menempati tile yang sama jika grid melarangnya; tangani tabrakan dengan sederhana.
- Unit yang mati harus dibersihkan dari semua referensi target milik unit lain.

### Perilaku AI Musuh

- **Archer:** pilih domba `Normal` terdekat yang belum ditarget archer lain (jika memungkinkan), bergerak sampai masuk `attackRange`, tembak, domba → `Burning`. Lalu cari target berikutnya.
- **Warrior:** pilih character player terdekat, kejar, serang. Jika target mati → cari target berikutnya.
- Jika tidak ada target valid → `Idle` atau patroli sederhana.

---

## Skor

Skor bertambah selama pemain bertahan. Default: kombinasi
- poin per detik bertahan,
- bonus per musuh terbunuh,
- bonus per domba yang berhasil di-heal.

Semua bobot ada di config.

---

## Config (semua angka balancing, jangan hardcode)

Tambahkan atau gunakan config yang sudah ada untuk:

- Unit: `maxHp` / `hitsToKill` (3), `attackCooldown`, `moveSpeed`, `archerRange`, `healDuration`.
- Domba: `burnDuration`, `maxSheep`, `sheepSpawnInterval`, jumlah awal.
- Spawn musuh: `enemySpawnInterval`, `enemyMaxCount`, `enemyArcherChance`, `enemyWarriorChance`.
- Spawn player: `playerSpawnInterval`, `playerMaxCount`, `playerWarriorChance`, `playerMonkChance`.
- Skor: bobot per detik, per kill, per heal.
- Opsional: kurva kesulitan (interval spawn musuh makin cepat seiring waktu).

---

## Keputusan Default (jika tidak ada arahan lain)

Gunakan default berikut, semuanya harus configurable:

1. **Pemilihan unit saat tap:** unit idle terdekat (jarak path). Jika semua sibuk, perintah diabaikan.
2. **Archer musuh:** punya range dan cooldown, **bisa diserang** warrior player, HP sama (3 hit).
3. **Target warrior musuh:** semua character player (warrior dan monk), prioritas terdekat.
4. **Warrior player yang idle:** menyerang musuh yang berada di tile bersebelahan secara otomatis, selain itu menunggu perintah.
5. **Monk idle:** tidak bergerak sendiri; hanya bertindak atas tap pemain.
6. **Domba `Normal`:** bergerak pelan acak (wander) atau diam. Pilih yang paling sederhana mengikuti asset yang tersedia.

---

## Urutan Pengerjaan yang Disarankan

1. Telusuri proyek dan config yang ada, lalu rangkum struktur singkat.
2. Model: `Unit`, `Sheep`, `GridMap`, `GameState`, `GameConfig`.
3. `PathfindingService` + unit test.
4. View interface + render map, unit, domba (dengan data dummy).
5. `Spawner` (domba, musuh, player).
6. State machine unit + `CombatResolver`.
7. `EnemyAI`.
8. `InputResolver` + penghubung tap dari View.
9. Siklus domba `Burning` dan heal oleh monk.
10. Skor, kondisi kalah, layar game over, restart.
11. Efek visual dan animasi (fire, heal, serang, mati).
12. Rapikan, cek semua angka sudah di config, dan uji manual.

Kerjakan bertahap. Setiap tahap harus bisa dijalankan dan diuji sebelum lanjut.

---

## Kriteria Selesai (Definition of Done)

- [ ] Tap domba terbakar → monk idle terdekat datang dan menyembuhkan.
- [ ] Tap musuh → warrior player terdekat mengejar dan membunuhnya dalam 3 serangan.
- [ ] Tap tile kosong tidak berefek.
- [ ] Archer musuh membakar domba, domba hilang setelah `burnDuration` jika tidak di-heal.
- [ ] Warrior musuh mengejar dan membunuh character player dalam 3 serangan.
- [ ] Musuh, player, dan domba spawn berkala sesuai config dan persentase random, serta menghormati batas maksimal.
- [ ] Game over tepat ketika jumlah domba = 0 pada satu waktu.
- [ ] Skor bertambah selama game berjalan dan tampil di UI.
- [ ] Tidak ada logika game di View, dan Model bebas dependensi engine.
- [ ] Tidak ada magic number; semua balancing ada di config.
- [ ] Tidak ada crash saat target hilang/mati di tengah aksi.

## Format Laporan Akhir

Setelah selesai, berikan laporan singkat berisi:
1. Daftar file yang dibuat/diubah.
2. Asumsi dan keputusan default yang dipakai.
3. Asset yang kurang atau memakai placeholder.
4. Cara menjalankan dan mengujinya.
5. Hal yang belum selesai atau saran perbaikan.