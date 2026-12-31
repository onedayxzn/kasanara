



<div align="center">

<img src="./docs/images/banner.svg" alt="Kasanara Banner" width="100%" />

<br />


<h3>Aplikasi pencatatan kas, anggaran, tagihan, dan hutang/piutang untuk Android</h3>

<p>
  <a href="https://github.com/onedayxzn/kasanara/releases/latest">
    <img src="https://img.shields.io/badge/%E2%AC%87%EF%B8%8F%20Download%20APK%20Terbaru-GitHub%20Releases-E85D35?style=for-the-badge" alt="Download Kasanara APK Terbaru" />
  </a>
</p>

<p>
  <a href="#-download--cara-install">Download</a> •
  <a href="#-video-promo-aplikasi">Video Promo</a> •
  <a href="#-tampilan-aplikasi">Tampilan</a> •
  <a href="#-fitur-utama">Fitur Utama</a> •
  <a href="#-cara-penggunaan">Cara Pakai</a> •
  <a href="#-keamanan--privasi">Keamanan</a>
</p>

</div>

---

## 📥 Download & Cara Install

1. Buka **[GitHub Releases](https://github.com/onedayxzn/kasanara/releases/latest)** melalui browser HP Android Anda.
2. Pada bagian **Assets**, ketuk file **`app-release.apk`** (atau **`kasanara.apk`**) untuk mengunduhnya.
3. Buka file APK dari notifikasi unduhan atau aplikasi *File Manager*.
4. Jika muncul peringatan izin *"Install unknown apps"* / *"Izinkan dari sumber ini"*, aktifkan izin untuk browser/file manager lalu kembali dan ketuk **Install**.
5. Setelah terpasang, ketuk **Buka** — Kasanara siap langsung digunakan **tanpa perlu registrasi akun**.

---

## 🎬 Video Aplikasi

<div align="center">



https://github.com/user-attachments/assets/70b61b28-8ae3-4b96-a3d3-7c2a5e8f6577



</div>

---

## 📱 Tampilan Aplikasi

<div align="center">

| Beranda (Ringkasan Keuangan) | Daftar Dompet | Hutang &amp; Cicilan |
| :---: | :---: | :---: |
| <img src="./docs/images/dashboard.png" alt="Beranda Kasanara" width="220" /> | <img src="./docs/images/wallets.png" alt="Daftar Dompet Kasanara" width="220" /> | <img src="./docs/images/debts.png" alt="Hutang dan Cicilan Kasanara" width="220" /> |

| Catatan Transaksi | Anggaran &amp; Batas Akhir | Pengingat Tagihan |
| :---: | :---: | :---: |
| <img src="./docs/images/transactions.png" alt="Catatan Transaksi Kasanara" width="220" /> | <img src="./docs/images/budgets.png" alt="Anggaran dan Batas Akhir Kasanara" width="220" /> | <img src="./docs/images/bills.png" alt="Pengingat Tagihan Kasanara" width="220" /> |

| Settings (Backup &amp; Keamanan) |
| :---: |
| <img src="./docs/images/sheets.png" alt="Settings Backup dan Keamanan Kasanara" width="220" /> |

</div>

---

## ✨ Fitur Utama

| Fitur | Ringkasan |
| :--- | :--- |
| 🚀 **Langsung Pakai** | Tanpa login wajib — data tersimpan lokal di perangkat dengan 5 kategori awal ber-ID tetap agar tidak terduplikasi saat sinkronisasi. |
| 👛 **Multi-Wallet & Transfer** | Kelola *Rekening Bank*, *Dompet Tunai*, *E-Wallet*, dan *Investasi*, lengkap dengan transfer antar-dompet otomatis. |
| 🤝 **Hutang, Piutang & Cicilan** | Catat **Hutang Saya** dan **Piutang** dengan skema cicilan **Per Minggu / Per 2 Minggu / Per Bulan**, estimasi per cicilan, jatuh tempo otomatis maju, riwayat pembayaran, serta pencatatan ke saldo dompet (`debt_in` / `debt_out`) tanpa mengganggu grafik Beranda. |
| 🧾 **Transaksi, Rutin & Mutasi PDF** | Catat *Pendapatan*, *Pengeluaran*, dan *Transfer* dengan pencarian, filter (`Hutang (+)` / `Hutang (-)`), **Transaksi Rutin Otomatis** (gaji/pengeluaran berkala), dan konfirmasi hapus aman. Tampilan **Catatan Transaksi** dibatasi maksimal **30 transaksi terbaru** agar ringan — lainnya diakses melalui **Mutasi** (**Simpan PDF** per dompet A4). |
| 📊 **Multi-Anggaran & Perpanjang 1-Klik** | Alokasi 1 kategori ke banyak dompet, tampilan 3 kolom **Terpakai / Sisa / Batas**, tanggal **`Berakhir: YYYY-MM-DD`**, badge **Berakhir** + filter **Semua / Aktif**, tombol **Perpanjang** 1-klik (anti-duplikat), peringatan over-budget, dan validasi anti-duplikat kategori otomatis. |
| 🔔 **Pengingat Tagihan** | Jadwal tagihan sekali bayar / berulang (*mingguan*, *bulanan*, *tahunan*, atau fleksibel **Per N Minggu / Per N Hari**), atur hari & jam notifikasi lokal, dan bayar dalam 1 tap. |
| 📈 **Beranda & Tren 6 Bulan** | Total saldo aktif, 4 tombol **Akses Cepat** (*Dompet*, *Anggaran*, *Tagihan*, *Hutang*), ringkasan **Hutang Saya / Piutang**, arus kas, grafik donat kategori, serta grafik **Tren 6 Bulan Terakhir** lengkap dengan perbandingan pengeluaran bulan ini vs bulan lalu. |
| ☁️ **Auto-Sync Google Sheets** | Sinkronisasi 2 arah ke Spreadsheet **`Kasanara - Data`** di Google Drive Anda dengan **8 tab** (`Wallets`, `Categories`, `Budgets`, `Transactions`, `Bills`, `Debts`, `DebtPayments`, `RecurringRules`), termasuk sinkronisasi data terhapus (tombstone) agar item yang dihapus tidak muncul kembali. |
| 🔐 **Kunci Biometrik / PIN & Backup JSON** | Proteksi aplikasi dengan sidik jari, wajah, atau PIN perangkat di menu **Settings**, serta ekspor/pulihkan seluruh data (termasuk tagihan, hutang, cicilan, dan jadwal rutin) dalam satu file `.json` offline. |

---

## 📖 Cara Penggunaan

<details>
<summary><b>1. Memulai &amp; Menambah Dompet</b></summary>

1. Buka aplikasi **Kasanara** — Anda akan langsung masuk ke halaman **Beranda** (*Ringkasan Keuangan*) dengan 4 tombol **Akses Cepat** (*Dompet*, *Anggaran*, *Tagihan*, *Hutang*).
2. Ketuk menu **Dompet** di bilah navigasi bawah (sub-tab **Saldo Dompet**).
3. Ketuk **+ Dompet**, isi nama dompet (misal: `Bank Nusantara`, `Dompet Digital`, `Cash`), pilih tipe, dan masukkan saldo awal.
4. Untuk memindahkan dana antar-dompet, ketuk **Transfer**, pilih dompet sumber, dompet tujuan, dan nominalnya.

</details>

<details>
<summary><b>2. Mengelola Hutang, Piutang &amp; Cicilan</b></summary>

1. Buka menu **Dompet** lalu pilih sub-tab **Hutang & Piutang** (atau ketuk tombol **Hutang** / kartu **Hutang & Piutang** pada halaman **Beranda**).
2. Ketuk **+ Catat**, pilih jenis (**Hutang Saya** atau **Piutang**), isi nama pihak/orang, keperluan, dan nominal.
3. Centang **Skema Cicilan Berkala** jika pembayaran bertahap, pilih frekuensi (**Per Minggu**, **Per 2 Minggu**, atau **Per Bulan**), lalu isi tenor (opsional) untuk melihat estimasi nominal per cicilan otomatis.
4. Centang **Catat ke saldo dompet** jika ingin saldo dompet langsung ikut berubah tanpa mempengaruhi grafik Pemasukan/Pengeluaran di Beranda.
5. Ketuk **Bayar / Terima** (atau **Bayar Cicilan / Terima Cicilan**) untuk mencatat pembayaran — tanggal jatuh tempo otomatis bergeser ke periode berikutnya. Ketuk ikon **Riwayat** untuk melihat atau menghapus riwayat pembayaran (dengan konfirmasi).

</details>

<details>
<summary><b>3. Mencatat, Transaksi Rutin &amp; Memfilter Transaksi</b></summary>

1. Ketuk menu **Catat** di bilah navigasi bawah.
2. Ketuk **+ Catat**, pilih tipe (*Pengeluaran*, *Pendapatan*, atau *Transfer*), pilih dompet, kategori, nominal, tanggal, dan deskripsi.
3. Untuk gaji atau transaksi berkala, ketuk tombol **Rutin** untuk membuat jadwal otomatis (*Bulanan*, *Mingguan*, *2 Mingguan*, *Tahunan*) beserta tombol **Aktif / Jeda**.
4. Jika mencatat **Pengeluaran** pada kategori yang memiliki anggaran, kolom **Anggaran (Opsional)** otomatis menyesuaikan dengan kategori dan dompet yang dipilih.
5. Jika nominal pengeluaran melebihi sisa anggaran, akan muncul peringatan beserta opsi **Tambahkan kekurangan dari budget lain** untuk mencatat selisihnya ke budget cadangan tanpa mengurangi batas budget tersebut.
6. **Catatan Transaksi** menampilkan maksimal **30 transaksi terbaru**. Untuk melihat transaksi lainnya atau mencetak laporan, ketuk tombol **Mutasi** (atau **Buka Mutasi**), atur filter, lalu ketuk **Simpan PDF**.
7. Gunakan bar pencarian & tombol **Filter** untuk menyaring transaksi (termasuk `Hutang (+)` dan `Hutang (-)`), atau ketuk ikon **Edit** / **Hapus** (dengan dialog konfirmasi).

</details>

<details>
<summary><b>4. Mengatur Kategori &amp; Memantau Sisa Anggaran</b></summary>

1. Ketuk menu **Anggaran** di bilah navigasi bawah.
2. Ketuk **+ Kategori** untuk menambah kategori baru beserta warnanya (sistem otomatis mencegah duplikasi nama & tipe kategori yang sama).
3. Ketuk **+ Anggaran**, pilih kategori, lalu pilih mode **Per Dompet (Banyak)** untuk membagi batas ke beberapa dompet sekaligus (atau **Semua Dompet** untuk 1 batas global), beserta periode tanggal.
4. Pada setiap kartu kategori dan alokasi dompet, Anda dapat langsung melihat **Terpakai**, **Sisa** (atau **Melebihi**), **Batas**, dan tanggal **`Berakhir: YYYY-MM-DD`**.
5. Jika ada anggaran yang sudah melewati tanggal akhir, badge merah **Berakhir**, filter **Semua / Aktif**, dan tombol **Perpanjang** 1-klik akan muncul otomatis untuk menyalin alokasi ke periode berikutnya.

</details>

<details>
<summary><b>5. Mengelola Pengingat Tagihan &amp; Pemberitahuan</b></summary>

1. Buka menu **Anggaran** lalu pilih sub-tab **Tagihan** (atau ketuk tombol **Tagihan** / **Bayar** pada banner tagihan di halaman **Beranda**).
2. Ketuk **+ Tagihan**, isi nama tagihan (misal: `Listrik`, `Internet`, `Kos`) dan nominalnya.
3. Pilih frekuensi (*Bulanan*, *Mingguan*, **Per N Minggu**, **Per N Hari**, *Tahunan*, atau *Sekali Bayar*). Untuk tagihan berulang, cukup pilih **Tanggal Tagihan Awal** — tanggal jatuh tempo akan dihitung otomatis (misalnya `7 Januari` + `8 minggu` → `4 Maret`).
4. Pilih **Hari Pengingat** (`Hari H`, `H-1`, `H-3`, `H-7`) dan **Jam Pengingat** notifikasi lokal sesuai kebutuhan Anda.
5. Saat tagihan siap dibayar, ketuk **Bayar**, pilih dompet sumber, lalu ketuk **Konfirmasi Bayar**.
6. Ketuk ikon **Lonceng** di pojok kanan atas kapan saja untuk melihat dropdown **Pemberitahuan** terkait tagihan jatuh tempo, peringatan anggaran, dan **hutang/piutang yang jatuh tempo ≤ 7 hari**.

</details>

<details>
<summary><b>6. Settings: Kunci Aplikasi, Google Sheets &amp; Backup JSON</b></summary>

**Keamanan Aplikasi**
- Ketuk menu **Settings** di bilah navigasi bawah, lalu aktifkan **Kunci Biometrik / PIN** agar Kasanara meminta verifikasi sidik jari, wajah, atau PIN perangkat saat dibuka.

**Sinkronisasi Google Sheets (Opsional)**
1. Di menu **Settings**, ketuk **Hubungkan Akun Google**, pilih akun Google Anda, dan izinkan akses.
2. Aplikasi akan otomatis membuat Spreadsheet bernama **`Kasanara - Data`** di Google Drive pribadi Anda (`Wallets`, `Categories`, `Budgets`, `Transactions`, `Bills`, `Debts`, `DebtPayments`, `RecurringRules`).
3. Selama toggle **Otomatis sinkronkan saat online** aktif, setiap perubahan data (termasuk penghapusan) disinkronkan otomatis di background saat perangkat online.

**Backup & Restore Offline**
- Ketuk **Export JSON** untuk menyimpan salinan seluruh data ke penyimpanan HP.
- Ketuk **Import JSON** lalu pilih file `.json` cadangan Anda untuk memulihkan seluruh dompet, kategori, anggaran, transaksi, tagihan, hutang, riwayat cicilan, dan jadwal rutin.

</details>

---

## 🔒 Keamanan & Privasi

- **Offline-First & Milik Anda:** Seluruh data keuangan tersimpan secara lokal di perangkat Anda. Jika sinkronisasi diaktifkan, data hanya dikirim ke Google Drive pribadi Anda.
- **Tanpa Auto-Backup Terbuka:** `android:allowBackup="false"` mencegah database lokal & konfigurasi ikut diekstrak melalui auto-backup.
- **Enkripsi Token OAuth:** Token akses & refresh Google Sheets disimpan terenkripsi menggunakan **Android Keystore (`AES/GCM/NoPadding`)**.
- **Proteksi CSRF OAuth:** Autentikasi Google menggunakan PKCE (`S256`) dan verifikasi parameter **`state`** acak pada redirect.
- **Kompatibilitas Luas:** Mendukung Android 7.0+ (`minSdk 24`) dengan *core library desugaring*.

---

<div align="center">

<img src="./docs/images/footer-banner.svg" alt="Kasanara Footer Banner" width="100%" />

</div>
