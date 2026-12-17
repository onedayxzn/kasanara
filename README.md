# Kasanara

**Kasanara** adalah aplikasi pencatatan kas dan pengelolaan anggaran keuangan untuk Android yang bekerja penuh secara **offline-first** dan dapat disinkronkan 2 arah ke **Google Sheets** pribadi Anda.

---

## Download & Cara Install (Android)

📥 **[Download Kasanara APK Terbaru (GitHub Releases)](https://github.com/onedayxzn/kasanara/releases/latest)**

### Langkah Install di HP Android
1. Buka link **[GitHub Releases](https://github.com/onedayxzn/kasanara/releases/latest)** di atas melalui browser HP Anda.
2. Pada bagian **Assets**, ketuk file **`app-release.apk`** (atau **`kasanara.apk`**) untuk mengunduhnya.
3. Setelah selesai, buka file APK tersebut dari notifikasi atau aplikasi *File Manager*.
4. Jika muncul peringatan izin *"Install unknown apps"* / *"Izinkan dari sumber ini"*, aktifkan izin untuk browser/file manager Anda lalu kembali dan ketuk **Install**.
5. Setelah terpasang, ketuk **Buka** dan Kasanara siap langsung digunakan tanpa perlu registrasi akun.

---

## Tampilan Aplikasi

| Dashboard (Home) | Multi-Wallet | Catat Transaksi |
| :---: | :---: | :---: |
| <img src="./docs/images/dashboard.png" alt="Dashboard Kasanara" width="220" /> | <img src="./docs/images/wallets.png" alt="Multi-Wallet Kasanara" width="220" /> | <img src="./docs/images/transactions.png" alt="Catat Transaksi Kasanara" width="220" /> |

| Multi-Anggaran &amp; Sisa | Pengingat Tagihan | Google Sheets &amp; Backup |
| :---: | :---: | :---: |
| <img src="./docs/images/budgets.png" alt="Multi-Anggaran Kasanara" width="220" /> | <img src="./docs/images/bills.png" alt="Pengingat Tagihan Kasanara" width="220" /> | <img src="./docs/images/sheets.png" alt="Google Sheets Sync Kasanara" width="220" /> |

---

## Fitur Utama

- **Langsung Pakai Tanpa Login**: Buka aplikasi dan langsung mulai mencatat — data tersimpan aman di perangkat dan 5 kategori awal (*Makanan*, *Transportasi*, *Utilitas*, *Belanja*, *Gaji*) langsung tersedia.
- **Multi-Wallet & Transfer Antar-Dompet**: Kelola berbagai sumber dana (*Rekening Bank*, *Dompet Tunai*, *E-Wallet*, *Investasi*) serta catat pemindahan saldo antar-dompet secara otomatis.
- **Pencatatan Transaksi & Cetak Mutasi PDF**: Catat *Pendapatan*, *Pengeluaran*, dan *Transfer*, lengkap dengan fitur **Edit**, **Hapus**, filter berdasarkan tipe, dompet, rentang tanggal, pencarian deskripsi, serta **Simpan PDF Mutasi** yang dipisahkan per dompet dalam satu dokumen A4.
- **Multi-Anggaran & Sisa Anggaran**: Buat target anggaran untuk lintas semua dompet maupun alokasi **banyak dompet dalam 1 kategori** (misal *Jajan* di *Cash*, *bluBCA*, dan *GoPay*), pantau total terpakai & **sisa anggaran**, serta dapatkan peringatan otomatis jika ada pengeluaran di luar dompet anggaran atau melebihi batas (dengan opsi menutup kekurangan dari budget lain).
- **Pengingat Tagihan (*Bill Reminders*)**: Jadwalkan tagihan sekali bayar maupun berulang (*mingguan*, *bulanan*, *tahunan*, atau fleksibel **Per N Minggu** / **Per N Hari** dengan jatuh tempo otomatis dari tanggal awal), atur hari (`Hari H`, `H-1`, `H-3`, `H-7`) & **jam pengingat** notifikasi lokal Android, dan bayar dalam 1 tap untuk otomatis mencatat transaksi pengeluaran serta memperpanjang jadwal berikutnya.
- **Dashboard Grafik Real-Time**: Lihat total saldo seluruh dompet, perbandingan pemasukan vs pengeluaran, grafik pengeluaran per kategori, dan progres anggaran.
- **Sinkronisasi 2 Arah & Auto-Sync Google Sheets**: Hubungkan akun Google Anda agar aplikasi otomatis membuat 1 Spreadsheet (`Kasanara - Data`) di Google Drive (`Wallets`, `Categories`, `Budgets`, `Transactions`) dan menyinkronkan perubahan data secara otomatis di background saat perangkat online.
- **Backup & Restore JSON Offline**: Ekspor seluruh data ke file `.json` dan pulihkan kembali kapan saja tanpa perlu koneksi internet.

---

## Cara Penggunaan

### 1. Memulai & Menambah Dompet
1. Buka aplikasi **Kasanara** — Anda akan langsung masuk ke halaman **Home** (*Dashboard*).
2. Ketuk menu **Dompet** di bilah navigasi bawah.
3. Ketuk **Tambah Dompet**, isi nama dompet (misal: `BCA Utama`, `GoPay`, `Dompet Tunai`), pilih tipe, dan masukkan saldo awal.
4. Untuk memindahkan dana antar-dompet, ketuk **Transfer**, pilih dompet sumber, dompet tujuan, dan nominalnya.

### 2. Mencatat, Mengedit & Memfilter Transaksi
1. Ketuk menu **Catat** di bilah navigasi bawah.
2. Ketuk **Catat Transaksi**, pilih tipe (*Pengeluaran*, *Pendapatan*, atau *Transfer Antar-Dompet*), pilih dompet, kategori, nominal, tanggal, dan deskripsi.
3. Jika mencatat **Pengeluaran** pada kategori yang memiliki anggaran, kolom **Anggaran (Opsional)** otomatis menyesuaikan dengan kategori dan dompet yang dipilih.
4. Jika nominal pengeluaran melebihi sisa anggaran, akan muncul peringatan beserta opsi **Tambahkan kekurangan dari budget lain** untuk mencatat selisihnya ke budget cadangan tanpa mengurangi batas budget tersebut.
5. Ketuk tombol **Mutasi** di pojok kanan atas untuk memfilter mutasi berdasarkan dompet, tipe, dan rentang tanggal, lalu ketuk **Simpan PDF** untuk menyimpan laporan mutasi per dompet.
6. Gunakan bar pencarian & tombol **Filter** untuk menyaring transaksi, atau ketuk ikon **Edit** / **Hapus** pada transaksi (saldo dompet otomatis terhitung ulang).

### 3. Mengatur Kategori & Memantau Sisa Anggaran
1. Ketuk menu **Budget** di bilah navigasi bawah.
2. Ketuk **Kategori** jika ingin menambah kategori baru beserta warna grafiknya.
3. Ketuk **Tambah Anggaran**, pilih kategori, lalu pilih mode **Per Dompet (Banyak)** untuk membagi batas ke beberapa dompet sekaligus (atau **Semua Dompet** untuk 1 batas global), beserta periode tanggal.
4. Pada setiap kartu kategori dan di halaman **Home**, Anda dapat langsung melihat total gabungan **Terpakai**, **Sisa** (atau **Melebihi**), **Batas** anggaran, rincian per dompet, tombol cepat **`+ Dompet`**, serta peringatan jika ada pengeluaran di luar dompet anggaran.

### 4. Mengelola Pengingat Tagihan & Pemberitahuan
1. Buka menu **Budget** di bilah navigasi bawah lalu pilih sub-tab **Tagihan** (atau ketuk tombol **Bayar** pada banner tagihan di halaman **Home**).
2. Ketuk **+ Tagihan**, isi nama tagihan (misal: `Listrik PLN`, `Internet`, `Kos`) dan nominalnya.
3. Pilih frekuensi (*Bulanan*, *Mingguan*, **Per N Minggu**, **Per N Hari**, *Tahunan*, atau *Sekali Bayar*). Untuk tagihan berulang, cukup pilih **Tanggal Tagihan Awal** — tanggal jatuh tempo akan dihitung otomatis (misalnya `7 Januari` + `8 minggu` → `4 Maret`).
4. Pilih **Hari Pengingat** (`Hari H`, `H-1`, `H-3`, `H-7`) dan **Jam Pengingat** notifikasi lokal sesuai kebutuhan Anda.
5. Saat tagihan siap dibayar, ketuk **Bayar**, pilih dompet sumber, lalu ketuk **Konfirmasi Bayar** — saldo dompet otomatis terpotong, transaksi tercatat di menu **Catat**, dan tanggal jatuh tempo tagihan berulang otomatis maju ke periode berikutnya.
6. Ketuk ikon **Lonceng** di pojok kanan atas kapan saja untuk melihat dropdown **Pemberitahuan** terkait tagihan jatuh tempo dan peringatan anggaran.

### 5. Sinkronisasi ke Google Sheets (Opsional)
1. Ketuk menu **Sheets** di bilah navigasi bawah.
2. Ketuk **Hubungkan Akun Google**, pilih akun Google Anda, dan izinkan akses.
3. Aplikasi akan otomatis membuat Spreadsheet bernama **`Kasanara - Data`** di Google Drive pribadi Anda.
4. Selama toggle **Otomatis sinkronkan saat online** aktif, setiap perubahan data (dompet, kategori, anggaran, transaksi, atau pembayaran tagihan) akan langsung disinkronkan otomatis di background begitu perangkat terhubung ke internet.
5. Anda juga bisa mengetuk **Sinkronkan Sekarang** kapan saja untuk menarik atau mengirim pembaruan secara manual.

### 6. Backup & Restore Offline (Tanpa Google Sheets)
Jika Anda memilih tidak menghubungkan akun Google:
- Di menu **Sheets**, ketuk **Export JSON** untuk menyimpan salinan seluruh data ke penyimpanan HP.
- Sebelum atau sesudah menginstal ulang aplikasi, ketuk **Import JSON** lalu pilih file `.json` cadangan Anda untuk memulihkan seluruh dompet, kategori, anggaran, transaksi, dan pengingat tagihan.
