import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final String[] NAMA_PAKET = {"Hemat Sehat (Aqua + Roti)"};
    private static final String[][] ISI_PAKET = {{"BRG001", "BRG002"}};
    private static final String[] METODE_BAYAR = {"Tunai", "Debit", "QRIS"};

    public static void main(String[] args) {
        if (KoneksiDB.getConnection() == null) {
            System.out.println("Program dihentikan karena database belum terhubung.");
            return;
        }

        Scanner input = new Scanner(System.in);
        inputDataBarang(input);
        System.out.println();
        transaksiPenjualan(input);
        input.close();
    }

    private static void inputDataBarang(Scanner input) {
        System.out.println("=== INPUT DATA BARANG ===");
        String idBarang = bacaTeksWajib(input, "ID Barang   : ");
        String namaBarang = bacaTeksWajib(input, "Nama Barang : ");
        int harga = bacaInt(input, "Harga       : ", 0);
        int stok = bacaInt(input, "Stok        : ", 0);

        Barang barang = new Barang(idBarang, namaBarang, harga, stok);
        if (simpanBarang(barang)) {
            System.out.println("Data barang berhasil disimpan!");
        }
    }

    private static boolean simpanBarang(Barang barang) {
        Connection conn = KoneksiDB.getConnection();
        if (conn == null) {
            System.out.println("Data barang gagal disimpan!");
            return false;
        }

        String sql = "INSERT INTO barang (id_barang, nama_barang, harga, stok) VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE nama_barang = ?, harga = ?, stok = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, barang.getIdBarang());
            ps.setString(2, barang.getNamaBarang());
            ps.setDouble(3, barang.getHarga());
            ps.setInt(4, barang.getStok());
            ps.setString(5, barang.getNamaBarang());
            ps.setDouble(6, barang.getHarga());
            ps.setInt(7, barang.getStok());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Data barang gagal disimpan: " + e.getMessage());
            return false;
        }
    }

    private static Barang cariBarang(String idBarang) {
        Connection conn = KoneksiDB.getConnection();
        if (conn == null) {
            return null;
        }

        String sql = "SELECT id_barang, nama_barang, harga, stok FROM barang WHERE id_barang = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idBarang);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Barang(
                            rs.getString("id_barang"),
                            rs.getString("nama_barang"),
                            rs.getDouble("harga"),
                            rs.getInt("stok"));
                }
            }
        } catch (SQLException e) {
            System.out.println("Gagal membaca data barang: " + e.getMessage());
        }
        return null;
    }

    private static void transaksiPenjualan(Scanner input) {
        System.out.println("=== TRANSAKSI PENJUALAN ===");
        String kodeMember = bacaTeks(input, "Kode Member (kosong jika non-member): ");
        boolean pakaiPaket = bacaYaTidak(input, "Pilih Paket Bundling? (Y/T): ");

        List<Barang> daftarBarang = new ArrayList<>();
        List<Integer> daftarJumlah = new ArrayList<>();

        if (pakaiPaket) {
            if (!isiDariPaket(input, daftarBarang, daftarJumlah)) {
                System.out.println("Transaksi dibatalkan.");
                return;
            }
        } else {
            isiManual(input, daftarBarang, daftarJumlah);
        }

        if (daftarBarang.isEmpty()) {
            System.out.println("Tidak ada barang yang dibeli. Transaksi dibatalkan.");
            return;
        }

        String metodeBayar = bacaMetodeBayar(input);

        Transaksi transaksi;
        if (kodeMember.isEmpty()) {
            transaksi = new PenjualanReguler(daftarBarang, daftarJumlah, metodeBayar);
        } else {
            transaksi = new PenjualanMember(daftarBarang, daftarJumlah, metodeBayar);
        }
        transaksi.prosesTransaksi();
    }

    private static boolean isiDariPaket(Scanner input, List<Barang> daftarBarang, List<Integer> daftarJumlah) {
        System.out.println("Pilih Paket:");
        for (int i = 0; i < NAMA_PAKET.length; i++) {
            double harga = hargaPaket(i);
            String info = (harga >= 0) ? Transaksi.formatRupiah(harga) : "tidak tersedia";
            System.out.println((i + 1) + ". " + NAMA_PAKET[i] + " - " + info);
        }

        int pilihan;
        do {
            pilihan = bacaInt(input, "Masukkan nomor paket: ", 1);
            if (pilihan > NAMA_PAKET.length) {
                System.out.println("Nomor paket tidak tersedia!");
            }
        } while (pilihan > NAMA_PAKET.length);

        for (String idBarang : ISI_PAKET[pilihan - 1]) {
            Barang barang = cariBarang(idBarang);
            if (barang == null) {
                System.out.println("Barang " + idBarang + " pada paket belum ada di database!");
                return false;
            }
            if (!tambahkanItem(daftarBarang, daftarJumlah, barang, 1)) {
                System.out.println("Stok " + barang.getNamaBarang() + " tidak mencukupi!");
                return false;
            }
        }
        return true;
    }

    private static double hargaPaket(int indeks) {
        double total = 0;
        for (String idBarang : ISI_PAKET[indeks]) {
            Barang barang = cariBarang(idBarang);
            if (barang == null) {
                return -1;
            }
            total += barang.getHarga();
        }
        return total;
    }

    private static void isiManual(Scanner input, List<Barang> daftarBarang, List<Integer> daftarJumlah) {
        while (true) {
            String idBarang = bacaTeks(input, "ID Barang (kosongkan jika selesai): ");
            if (idBarang.isEmpty()) {
                return;
            }

            Barang barang = cariBarang(idBarang);
            if (barang == null) {
                System.out.println("Barang tidak ditemukan!");
                continue;
            }

            System.out.println(barang.getNamaBarang() + " - " + Transaksi.formatRupiah(barang.getHarga())
                    + " (stok: " + barang.getStok() + ")");
            int jumlah = bacaInt(input, "Jumlah      : ", 1);
            if (!tambahkanItem(daftarBarang, daftarJumlah, barang, jumlah)) {
                System.out.println("Stok tidak mencukupi!");
            }
        }
    }

    private static boolean tambahkanItem(List<Barang> daftarBarang, List<Integer> daftarJumlah,
                                         Barang barang, int jumlah) {
        int indeks = -1;
        for (int i = 0; i < daftarBarang.size(); i++) {
            if (daftarBarang.get(i).getIdBarang().equals(barang.getIdBarang())) {
                indeks = i;
            }
        }

        int sudahDipilih = (indeks >= 0) ? daftarJumlah.get(indeks) : 0;
        if (sudahDipilih + jumlah > barang.getStok()) {
            return false;
        }

        if (indeks >= 0) {
            daftarJumlah.set(indeks, sudahDipilih + jumlah);
        } else {
            daftarBarang.add(barang);
            daftarJumlah.add(jumlah);
        }
        return true;
    }

    private static String bacaMetodeBayar(Scanner input) {
        while (true) {
            String metode = bacaTeks(input, "Metode Bayar (Tunai/Debit/QRIS): ");
            for (String pilihan : METODE_BAYAR) {
                if (pilihan.equalsIgnoreCase(metode)) {
                    return pilihan;
                }
            }
            System.out.println("Metode bayar tidak valid!");
        }
    }

    private static String bacaTeks(Scanner input, String label) {
        System.out.print(label);
        return input.nextLine().trim();
    }

    private static String bacaTeksWajib(Scanner input, String label) {
        while (true) {
            String teks = bacaTeks(input, label);
            if (!teks.isEmpty()) {
                return teks;
            }
            System.out.println("Data tidak boleh kosong!");
        }
    }

    private static int bacaInt(Scanner input, String label, int minimal) {
        while (true) {
            try {
                int nilai = Integer.parseInt(bacaTeks(input, label));
                if (nilai >= minimal) {
                    return nilai;
                }
                System.out.println("Nilai minimal " + minimal + "!");
            } catch (NumberFormatException e) {
                System.out.println("Input harus berupa angka bulat!");
            }
        }
    }

    private static boolean bacaYaTidak(Scanner input, String label) {
        while (true) {
            String jawaban = bacaTeks(input, label);
            if (jawaban.equalsIgnoreCase("Y")) {
                return true;
            }
            if (jawaban.equalsIgnoreCase("T")) {
                return false;
            }
            System.out.println("Masukkan Y atau T!");
        }
    }
}
