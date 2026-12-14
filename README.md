# Kasanara

**Kasanara** adalah aplikasi pencatatan kas dan pengelolaan anggaran keuangan untuk Android yang bekerja penuh secara **offline-first** dan dapat disinkronkan 2 arah ke **Google Sheets** pribadi Anda.

---

## Tampilan Aplikasi

| Dashboard (Home) | Multi-Wallet | Catat Transaksi |
| :---: | :---: | :---: |
| <img src="./docs/images/dashboard.png" alt="Dashboard Kasanara" width="220" /> | <img src="./docs/images/wallets.png" alt="Multi-Wallet Kasanara" width="220" /> | <img src="./docs/images/transactions.png" alt="Catat Transaksi Kasanara" width="220" /> |

| Multi-Anggaran &amp; Sisa | Google Sheets &amp; Backup |
| :---: | :---: |
| <img src="./docs/images/budgets.png" alt="Multi-Anggaran Kasanara" width="220" /> | <img src="./docs/images/sheets.png" alt="Google Sheets Sync Kasanara" width="220" /> |

---

## Fitur Utama

- **Langsung Pakai Tanpa Login**: Buka aplikasi dan langsung mulai mencatat — data tersimpan aman di perangkat dan 5 kategori awal (*Makanan*, *Transportasi*, *Utilitas*, *Belanja*, *Gaji*) langsung tersedia.
- **Multi-Wallet & Transfer Antar-Dompet**: Kelola berbagai sumber dana (*Rekening Bank*, *Dompet Tunai*, *E-Wallet*, *Investasi*) serta catat pemindahan saldo antar-dompet secara otomatis.
- **Pencatatan Transaksi Lengkap**: Catat *Pendapatan*, *Pengeluaran*, dan *Transfer*, lengkap dengan fitur **Edit**, **Hapus**, serta filter berdasarkan tipe, dompet, rentang tanggal, dan pencarian deskripsi.
- **Multi-Anggaran & Sisa Anggaran**: Buat target anggaran untuk dompet tertentu maupun lintas semua dompet, lalu pantau jumlah terpakai, persentase, dan **sisa anggaran** yang masih dapat digunakan.
- **Pengingat Tagihan (*Bill Reminders*)**: Jadwalkan tagihan sekali bayar maupun berulang (*mingguan*, *bulanan*, *tahunan*), terima notifikasi lokal Android sebelum jatuh tempo (`Hari H`, `H-1`, `H-3`, atau `H-7`), dan bayar dalam 1 tap untuk otomatis mencatat transaksi pengeluaran serta memperpanjang jadwal tagihan berikutnya.
- **Dashboard Grafik Real-Time**: Lihat total saldo seluruh dompet, perbandingan pemasukan vs pengeluaran, grafik pengeluaran per kategori, dan progres anggaran.
- **Sinkronisasi 2 Arah Google Sheets**: Hubungkan akun Google Anda agar aplikasi otomatis membuat 1 Spreadsheet (`Kasanara - Data`) di Google Drive dengan 4 tab (`Wallets`, `Categories`, `Budgets`, `Transactions`) dan menyinkronkan data saat perangkat online.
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
3. Gunakan bar filter di bagian atas untuk menyaring transaksi berdasarkan tipe, dompet, tanggal mulai–selesai, atau kata kunci deskripsi.
4. Ketuk ikon **Edit** pada transaksi jika ingin mengubah nominal/catatan, atau ikon **Hapus** untuk menghapusnya (saldo dompet otomatis terhitung ulang).

### 3. Mengatur Kategori & Memantau Sisa Anggaran
1. Ketuk menu **Budget** di bilah navigasi bawah.
2. Ketuk **Kategori** jika ingin menambah kategori baru beserta warna grafiknya.
3. Ketuk **Tambah Anggaran**, pilih kategori, cakupan dompet (*Semua Dompet* atau dompet tertentu), batas anggaran, dan periode tanggal.
4. Pada setiap kartu anggaran dan di halaman **Home**, Anda dapat langsung melihat nominal **Terpakai**, **Sisa** yang masih bisa digunakan (atau **Melebihi** jika melewati batas), dan **Batas** anggaran.

### 4. Mengelola Pengingat Tagihan
1. Ketuk ikon **Lonceng** di pojok kanan atas header (atau tombol **Lihat & Bayar** pada banner tagihan di halaman **Home**).
2. Ketuk **Tambah Tagihan**, isi nama tagihan (misal: `Listrik PLN`, `Internet`, `Kos`), nominal, tanggal jatuh tempo, frekuensi (*Sekali Bayar*, *Mingguan*, *Bulanan*, *Tahunan*), serta waktu pengingat (`Hari H`, `H-1`, `H-3`, atau `H-7`).
3. Aplikasi akan menjadwalkan notifikasi lokal secara otomatis di perangkat Android pada pukul 09:00 sesuai jadwal pengingat Anda.
4. Saat tagihan siap dibayar, ketuk **Bayar**, pilih dompet sumber, lalu konfirmasi — saldo dompet otomatis terpotong, transaksi tercatat di menu **Catat**, dan tanggal jatuh tempo tagihan berulang otomatis maju ke periode berikutnya.

### 5. Sinkronisasi ke Google Sheets (Opsional)
1. Ketuk menu **Sheets** di bilah navigasi bawah.
2. Masukkan **Google OAuth Client ID** lalu ketuk **Hubungkan Akun Google** dan pilih akun Google Anda.
3. Aplikasi akan otomatis membuat Spreadsheet bernama **`Kasanara - Data`** di Google Drive Anda.
4. Selama opsi **Otomatis sinkronkan 2-arah ke Google Sheets saat online** aktif, perubahan yang Anda buat saat offline akan otomatis dikirim ke Google Sheets begitu internet kembali terhubung.
5. Jika Anda mengedit angka langsung di Google Sheets, ketuk **Sinkronkan 2 Arah Sekarang** (atau tombol status **Online & Synced** di pojok kanan atas) untuk menarik pembaruannya ke aplikasi.

### 6. Backup & Restore Offline (Tanpa Google Sheets)
Jika Anda memilih tidak menghubungkan akun Google:
- Di menu **Sheets**, ketuk **Export Backup JSON** untuk menyimpan salinan seluruh data ke penyimpanan HP.
- Sebelum atau sesudah menginstal ulang aplikasi, ketuk **Import Restore JSON** lalu pilih file `.json` cadangan Anda untuk memulihkan seluruh dompet, kategori, anggaran, transaksi, dan pengingat tagihan.
