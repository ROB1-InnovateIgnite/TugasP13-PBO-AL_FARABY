import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PenjualanMember implements Transaksi {
    private static final double PERSEN_DISKON = 10;

    private final List<Barang> daftarBarang;
    private final List<Integer> daftarJumlah;
    private final String metodeBayar;

    public PenjualanMember(List<Barang> daftarBarang, List<Integer> daftarJumlah, String metodeBayar) {
        this.daftarBarang = daftarBarang;
        this.daftarJumlah = daftarJumlah;
        this.metodeBayar = metodeBayar;
    }

    @Override
    public void prosesTransaksi() {
        double total = hitungTotal();
        double diskon = total * PERSEN_DISKON / 100;
        double totalBayar = total - diskon;

        System.out.println("Total Belanja   : " + Transaksi.formatRupiah(total));
        System.out.println("Diskon Member   : " + Transaksi.formatRupiah(diskon));
        System.out.println("Total Bayar     : " + Transaksi.formatRupiah(totalBayar));
        System.out.println("Metode Bayar    : " + metodeBayar);

        Connection conn = KoneksiDB.getConnection();
        if (conn == null) {
            System.out.println("Transaksi dibatalkan karena koneksi database gagal.");
            return;
        }

        int sudahDikurangi = 0;
        try {
            conn.setAutoCommit(false);
            for (int i = 0; i < daftarBarang.size(); i++) {
                daftarBarang.get(i).kurangiStok(daftarJumlah.get(i));
                sudahDikurangi++;
            }
            String kode = buatKodeTransaksi(conn);
            LocalDateTime waktu = LocalDateTime.now();
            int idTransaksi = simpanTransaksi(conn, kode, waktu, total, diskon, totalBayar);
            simpanDetail(conn, idTransaksi);
            conn.commit();
            cetakStruk(kode, waktu, total, diskon, totalBayar);
        } catch (SQLException | IllegalArgumentException e) {
            for (int i = 0; i < sudahDikurangi; i++) {
                daftarBarang.get(i).tambahStok(daftarJumlah.get(i));
            }
            batalkan(conn);
            System.out.println("Transaksi gagal: " + e.getMessage());
        } finally {
            aktifkanAutoCommit(conn);
        }
    }

    private double hitungTotal() {
        double total = 0;
        for (int i = 0; i < daftarBarang.size(); i++) {
            total += daftarBarang.get(i).getHarga() * daftarJumlah.get(i);
        }
        return total;
    }

    private String buatKodeTransaksi(Connection conn) throws SQLException {
        String sql = "SELECT COALESCE(MAX(id_transaksi), 0) + 1 FROM transaksi";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return String.format("TRS%03d", rs.getInt(1));
        }
    }

    private int simpanTransaksi(Connection conn, String kode, LocalDateTime waktu,
                                double total, double diskon, double totalBayar) throws SQLException {
        String sql = "INSERT INTO transaksi (kode_transaksi, tanggal, total, diskon, total_bayar, "
                + "metode_pembayaran, status_member) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, kode);
            ps.setTimestamp(2, Timestamp.valueOf(waktu));
            ps.setDouble(3, total);
            ps.setDouble(4, diskon);
            ps.setDouble(5, totalBayar);
            ps.setString(6, metodeBayar);
            ps.setString(7, "MEMBER");
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("ID transaksi tidak berhasil dibuat");
    }

    private void simpanDetail(Connection conn, int idTransaksi) throws SQLException {
        String sqlDetail = "INSERT INTO detail_transaksi (id_transaksi, id_barang, jumlah, harga, subtotal) "
                + "VALUES (?, ?, ?, ?, ?)";
        String sqlStok = "UPDATE barang SET stok = stok - ? WHERE id_barang = ?";
        try (PreparedStatement detail = conn.prepareStatement(sqlDetail);
             PreparedStatement stok = conn.prepareStatement(sqlStok)) {
            for (int i = 0; i < daftarBarang.size(); i++) {
                Barang barang = daftarBarang.get(i);
                int jumlah = daftarJumlah.get(i);

                detail.setInt(1, idTransaksi);
                detail.setString(2, barang.getIdBarang());
                detail.setInt(3, jumlah);
                detail.setDouble(4, barang.getHarga());
                detail.setDouble(5, barang.getHarga() * jumlah);
                detail.executeUpdate();

                stok.setInt(1, jumlah);
                stok.setString(2, barang.getIdBarang());
                stok.executeUpdate();
            }
        }
    }

    private void cetakStruk(String kode, LocalDateTime waktu, double total, double diskon, double totalBayar) {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
        System.out.println();
        System.out.println("=== STRUK TRANSAKSI ===");
        System.out.println("No. Transaksi : " + kode);
        System.out.println("Tanggal       : " + waktu.format(format));
        for (int i = 0; i < daftarBarang.size(); i++) {
            String label = (i == 0) ? "Item          : " : "                ";
            System.out.println(label + daftarBarang.get(i).getNamaBarang() + " x " + daftarJumlah.get(i));
        }
        System.out.println("Total         : " + Transaksi.formatRupiah(total));
        System.out.println("Diskon        : " + Transaksi.formatRupiah(diskon));
        System.out.println("Bayar         : " + Transaksi.formatRupiah(totalBayar));
        System.out.println("Terima Kasih...:)");
    }

    private void batalkan(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException e) {
            System.out.println("Rollback gagal: " + e.getMessage());
        }
    }

    private void aktifkanAutoCommit(Connection conn) {
        try {
            conn.setAutoCommit(true);
        } catch (SQLException e) {
            System.out.println("Gagal mengembalikan auto commit: " + e.getMessage());
        }
    }
}
