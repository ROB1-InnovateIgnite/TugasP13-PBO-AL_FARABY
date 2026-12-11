import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

public interface Transaksi {
    void prosesTransaksi();

    static String formatRupiah(double nilai) {
        DecimalFormatSymbols simbol = new DecimalFormatSymbols();
        simbol.setGroupingSeparator('.');
        simbol.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0", simbol);
        return "Rp " + format.format(nilai);
    }
}
