# Tugas PBO - PERTEMUAN 13

Program Java berbasis konsol untuk mengelola data barang dan transaksi penjualan minimarket. Menerapkan konsep **Pemrograman Berorientasi Objek** (class, interface, implementasi/polimorfisme, enkapsulasi) dengan database **MySQL** melalui JDBC.

- Nama             : MUHAMMAD AL-FARABY YAZID 
- NPM               : 202443502140
- Mata Kuliah  : Pemrograman Berorientasi Objek (PBO)

## Struktur Proyek

```
Tugas-PBO-AL_FARABY/
├── src/
│   ├── Barang.java
│   ├── Transaksi.java
│   ├── PenjualanReguler.java
│   ├── PenjualanMember.java
│   ├── KoneksiDB.java
│   └── Main.java
├── database/
│   └── db_minimarket.sql
└── README.md
```

## Fitur

- Input data barang (stok awal) dan disimpan ke database.
- Transaksi penjualan dengan dua jenis pembeli: reguler dan member (diskon 10%).
- Paket bundling **Hemat Sehat (Aqua + Roti)**.
- Stok barang berkurang otomatis setelah transaksi.
- Struk transaksi dengan nomor otomatis (`TRS001`, `TRS002`, dst.) dan tanggal.
- Transaksi disimpan dengan commit/rollback, jadi data tetap konsisten bila terjadi kegagalan.

## Kebutuhan

- JDK 8 atau lebih baru
- MySQL / MariaDB (bisa lewat XAMPP atau Laragon)
- [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/) (file `.jar`)

## Cara Menjalankan

1. **Import database.** Jalankan file `database/db_minimarket.sql` melalui phpMyAdmin atau terminal:

   ```
   mysql -u root -p < database/db_minimarket.sql
   ```

2. **Cek konfigurasi koneksi** di `src/KoneksiDB.java`. Bawaannya `localhost:3306`, user `root`, password kosong. Sesuaikan jika berbeda.

3. **Compile dan jalankan.** Letakkan `mysql-connector-j-x.x.x.jar` di folder `lib/` (atau di mana pun, lalu sesuaikan path-nya).

   Windows:

   ```
   javac -cp "lib/mysql-connector-j-x.x.x.jar" -d out src/*.java
   java -cp "out;lib/mysql-connector-j-x.x.x.jar" Main
   ```

   Linux / macOS:

   ```
   javac -cp "lib/mysql-connector-j-x.x.x.jar" -d out src/*.java
   java -cp "out:lib/mysql-connector-j-x.x.x.jar" Main
   ```

   Jika memakai IDE (NetBeans, IntelliJ IDEA, Eclipse, VS Code), tambahkan file `.jar` Connector/J ke library proyek, lalu jalankan `Main`.

> Data barang `BRG002 (Roti Tawar)` sudah disertakan di `db_minimarket.sql` karena dibutuhkan paket bundling. Data `BRG001 (Aqua 600ml)` dimasukkan lewat menu input barang saat program dijalankan.

```
