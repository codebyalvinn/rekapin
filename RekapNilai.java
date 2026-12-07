import java.util.Scanner;

public class RekapNilai {
    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        String[] komponen = {"Tugas", "Kuis", "UTS", "UAS"};
        double[] nilai = new double[komponen.length];
        double total = 0;

        System.out.print("Masukkan nama mahasiswa : ");
        String nama = input.nextLine();

        for (int i = 0; i < komponen.length; i++) {
            do {
                System.out.print("Nilai " + komponen[i] + " (0-100) : ");
                nilai[i] = input.nextDouble();
                if (nilai[i] < 0 || nilai[i] > 100) {
                    System.out.println("Nilai harus antara 0 sampai 100!");
                }
            } while (nilai[i] < 0 || nilai[i] > 100);
            total += nilai[i];
        }

        double rata = total / nilai.length;

        String predikat;
        if (rata >= 85) {
            predikat = "A";
        } else if (rata >= 70) {
            predikat = "B";
        } else if (rata >= 55) {
            predikat = "C";
        } else {
            predikat = "D";
        }

        System.out.println("\n=== Rekap Nilai " + nama + " ===");
        for (int i = 0; i < komponen.length; i++) {
            String ket = (nilai[i] >= 60) ? "Lulus" : "Remedial";
            System.out.println(komponen[i] + "\t: " + nilai[i] + " (" + ket + ")");
        }
        System.out.println("Rata-rata\t: " + rata);
        System.out.println("Predikat\t: " + predikat);
        System.out.println("Status\t\t: " + (rata >= 60 ? "LULUS" : "TIDAK LULUS"));

        input.close();
    }
}
