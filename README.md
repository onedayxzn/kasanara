

https://github.com/user-attachments/assets/84ff66ae-4759-4ee6-982a-3f2dbcdadeb2

<div align="center">

<img src="./docs/images/banner.svg" alt="Kasanara Banner" width="100%" />

<br />


<h3>Aplikasi pencatatan kas, anggaran, tagihan, dan hutang/piutang untuk Android bergaya <em>Ukiyo-e</em></h3>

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

## 🎬 Video Promo Aplikasi

<div align="center">

<a href="https://github.com/onedayxzn/kasanara/raw/master/docs/images/kasanara_promo.mp4">
  <img src="./docs/images/promo_poster.png" alt="Tonton Video Promo Kasanara (HD MP4)" width="100%" />
</a>

<br />
<sub>▶️ <a href="./docs/images/kasanara_promo.mp4"><strong>Tonton Video Promo HD (1280×720 MP4, 18 detik)</strong></a></sub>

</div>

---

## 📱 Tampilan Aplikasi

<div align="center">

| Dashboard (Home) | Multi-Wallet | Hutang &amp; Cicilan |
| :---: | :---: | :---: |
| <img src="./docs/images/dashboard.png" alt="Dashboard Kasanara" width="220" /> | <img src="./docs/images/wallets.png" alt="Multi-Wallet Kasanara" width="220" /> | <img src="./docs/images/debts.png" alt="Hutang dan Cicilan Kasanara" width="220" /> |

| Catat Transaksi | Anggaran &amp; Batas Akhir | Pengingat Tagihan |
| :---: | :---: | :---: |
| <img src="./docs/images/transactions.png" alt="Catat Transaksi Kasanara" width="220" /> | <img src="./docs/images/budgets.png" alt="Anggaran dan Batas Akhir Kasanara" width="220" /> | <img src="./docs/images/bills.png" alt="Pengingat Tagihan Kasanara" width="220" /> |

| Google Sheets &amp; Backup |
| :---: |
| <img src="./docs/images/sheets.png" alt="Google Sheets Sync Kasanara" width="220" /> |

</div>

---

## ✨ Fitur Utama

| Fitur | Ringkasan |
| :--- | :--- |
| 🚀 **Langsung Pakai** | Tanpa login wajib — data tersimpan lokal di perangkat dengan 5 kategori awal ber-ID tetap agar tidak terduplikasi saat sinkronisasi. |
| 👛 **Multi-Wallet & Transfer** | Kelola *Rekening Bank*, *Dompet Tunai*, *E-Wallet*, dan *Investasi*, lengkap dengan transfer antar-dompet otomatis. |
| 🤝 **Hutang, Piutang & Cicilan** | Catat **Hutang Keluar** dan **Piutang (Masuk)** dengan skema cicilan **Per Minggu / Per 2 Minggu / Per Bulan**, estimasi per cicilan, jatuh tempo otomatis maju, riwayat pembayaran, serta pencatatan ke saldo dompet (`debt_in` / `debt_out`) tanpa mengganggu grafik Dashboard. |
| 🧾 **Transaksi & Mutasi PDF** | Catat *Pendapatan*, *Pengeluaran*, dan *Transfer* dengan pencarian, filter (`Hutang (+)` / `Hutang (-)`), edit/hapus. Tampilan **Buku Transaksi** dibatasi maksimal **30 transaksi terbaru** agar ringan — lainnya diakses melalui **Mutasi** (**Simpan PDF** per dompet A4). |
| 📊 **Multi-Anggaran & Batas Akhir** | Alokasi 1 kategori ke banyak dompet, tampilan 3 kolom **Terpakai / Sisa / Batas**, tanggal **`Berakhir: YYYY-MM-DD`**, badge **Berakhir** + filter **Semua / Aktif**, peringatan over-budget, dan validasi anti-duplikat kategori otomatis. |
| 🔔 **Pengingat Tagihan** | Jadwal tagihan sekali bayar / berulang (*mingguan*, *bulanan*, *tahunan*, atau fleksibel **Per N Minggu / Per N Hari**), atur hari & jam notifikasi lokal, dan bayar dalam 1 tap. |
| 📈 **Dashboard Real-Time** | Total saldo, kartu ringkasan **Hutang & Piutang**, perbandingan pemasukan vs pengeluaran, grafik donat kategori, dan progres anggaran. |
| ☁️ **Auto-Sync Google Sheets** | Sinkronisasi 2 arah ke Spreadsheet **`Kasanara - Data`** di Google Drive Anda dengan **6 tab** (`Wallets`, `Categories`, `Budgets`, `Transactions`, `Debts`, `DebtPayments`). |
| 💾 **Backup JSON Offline** | Ekspor dan pulihkan seluruh data (termasuk hutang & riwayat cicilan) dalam satu file `.json` tanpa koneksi internet. |

---

## 📖 Cara Penggunaan

<details>
<summary><b>1. Memulai &amp; Menambah Dompet</b></summary>

1. Buka aplikasi **Kasanara** — Anda akan langsung masuk ke halaman **Home** (*Dashboard*).
2. Ketuk menu **Dompet** di bilah navigasi bawah (sub-tab **Saldo Dompet**).
3. Ketuk **+ Dompet**, isi nama dompet (misal: `Bank Nusantara`, `Dompet Digital`, `Cash`), pilih tipe, dan masukkan saldo awal.
4. Untuk memindahkan dana antar-dompet, ketuk **Transfer**, pilih dompet sumber, dompet tujuan, dan nominalnya.

</details>

<details>
<summary><b>2. Mengelola Hutang, Piutang &amp; Cicilan</b></summary>

1. Buka menu **Dompet** lalu pilih sub-tab **Hutang** (atau ketuk kartu **Hutang & Piutang** pada halaman **Home**).
2. Ketuk **+ Catat**, pilih jenis (**Hutang Keluar** atau **Piutang (Masuk)**), isi nama pihak/orang, keperluan, dan nominal.
3. Centang **Skema Cicilan Berkala** jika pembayaran bertahap, pilih frekuensi (**Per Minggu**, **Per 2 Minggu**, atau **Per Bulan**), lalu isi tenor (opsional) untuk melihat estimasi nominal per cicilan otomatis.
4. Centang **Catat ke saldo dompet** jika ingin saldo dompet langsung ikut berubah tanpa mempengaruhi grafik Pemasukan/Pengeluaran di Dashboard.
5. Ketuk **Bayar / Terima** (atau **Bayar Cicilan / Terima Cicilan**) untuk mencatat pembayaran — tanggal jatuh tempo otomatis bergeser ke periode berikutnya. Ketuk ikon **Riwayat** untuk melihat atau menghapus riwayat pembayaran.

</details>

<details>
<summary><b>3. Mencatat, Mengedit &amp; Memfilter Transaksi</b></summary>

1. Ketuk menu **Catat** di bilah navigasi bawah.
2. Ketuk **+ Catat**, pilih tipe (*Pengeluaran*, *Pendapatan*, atau *Transfer*), pilih dompet, kategori, nominal, tanggal, dan deskripsi.
3. Jika mencatat **Pengeluaran** pada kategori yang memiliki anggaran, kolom **Anggaran (Opsional)** otomatis menyesuaikan dengan kategori dan dompet yang dipilih.
4. Jika nominal pengeluaran melebihi sisa anggaran, akan muncul peringatan beserta opsi **Tambahkan kekurangan dari budget lain** untuk mencatat selisihnya ke budget cadangan tanpa mengurangi batas budget tersebut.
5. **Buku Transaksi** menampilkan maksimal **30 transaksi terbaru**. Untuk melihat transaksi lainnya atau mencetak laporan, ketuk tombol **Mutasi** (atau **Buka Mutasi**), atur filter, lalu ketuk **Simpan PDF**.
6. Gunakan bar pencarian & tombol **Filter** untuk menyaring transaksi (termasuk `Hutang (+)` dan `Hutang (-)`), atau ketuk ikon **Edit** / **Hapus** pada transaksi.

</details>

<details>
<summary><b>4. Mengatur Kategori &amp; Memantau Sisa Anggaran</b></summary>

1. Ketuk menu **Budget** di bilah navigasi bawah.
2. Ketuk **+ Kategori** untuk menambah kategori baru beserta warnanya (sistem otomatis mencegah duplikasi nama & tipe kategori yang sama).
3. Ketuk **+ Anggaran**, pilih kategori, lalu pilih mode **Per Dompet (Banyak)** untuk membagi batas ke beberapa dompet sekaligus (atau **Semua Dompet** untuk 1 batas global), beserta periode tanggal.
4. Pada setiap kartu kategori dan alokasi dompet, Anda dapat langsung melihat **Terpakai**, **Sisa** (atau **Melebihi**), **Batas**, dan tanggal **`Berakhir: YYYY-MM-DD`**.
5. Jika ada anggaran yang sudah melewati tanggal akhir, badge merah **Berakhir** dan filter **Semua / Aktif** akan muncul otomatis di atas daftar anggaran.

</details>

<details>
<summary><b>5. Mengelola Pengingat Tagihan &amp; Pemberitahuan</b></summary>

1. Buka menu **Budget** lalu pilih sub-tab **Tagihan** (atau ketuk tombol **Bayar** pada banner tagihan di halaman **Home**).
2. Ketuk **+ Tagihan**, isi nama tagihan (misal: `Listrik`, `Internet`, `Kos`) dan nominalnya.
3. Pilih frekuensi (*Bulanan*, *Mingguan*, **Per N Minggu**, **Per N Hari**, *Tahunan*, atau *Sekali Bayar*). Untuk tagihan berulang, cukup pilih **Tanggal Tagihan Awal** — tanggal jatuh tempo akan dihitung otomatis (misalnya `7 Januari` + `8 minggu` → `4 Maret`).
4. Pilih **Hari Pengingat** (`Hari H`, `H-1`, `H-3`, `H-7`) dan **Jam Pengingat** notifikasi lokal sesuai kebutuhan Anda.
5. Saat tagihan siap dibayar, ketuk **Bayar**, pilih dompet sumber, lalu ketuk **Konfirmasi Bayar**.
6. Ketuk ikon **Lonceng** di pojok kanan atas kapan saja untuk melihat dropdown **Pemberitahuan** terkait tagihan jatuh tempo, peringatan anggaran, dan **hutang/piutang yang jatuh tempo ≤ 7 hari**.

</details>

<details>
<summary><b>6. Sinkronisasi Google Sheets &amp; Backup JSON Offline</b></summary>

**Sinkronisasi Google Sheets (Opsional)**
1. Ketuk menu **Sheets** di bilah navigasi bawah.
2. Ketuk **Hubungkan Akun Google**, pilih akun Google Anda, dan izinkan akses.
3. Aplikasi akan otomatis membuat Spreadsheet bernama **`Kasanara - Data`** di Google Drive pribadi Anda (`Wallets`, `Categories`, `Budgets`, `Transactions`, `Debts`, `DebtPayments`).
4. Selama toggle **Otomatis sinkronkan saat online** aktif, setiap perubahan data disinkronkan otomatis di background saat perangkat online.

**Backup & Restore Offline**
- Ketuk **Export JSON** untuk menyimpan salinan seluruh data ke penyimpanan HP.
- Ketuk **Import JSON** lalu pilih file `.json` cadangan Anda untuk memulihkan seluruh dompet, kategori, anggaran, transaksi, tagihan, hutang, dan riwayat cicilan.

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
