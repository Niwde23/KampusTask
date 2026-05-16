package id.edwin.tasktrek;

public class Schedule {
    private String id, mataKuliah, ruangan, hari, waktuMulai, waktuSelesai, pengingat;

    public Schedule() { } // Wajib ada constructor kosong untuk Firebase

    public Schedule(String id, String mataKuliah, String ruangan, String hari, String waktuMulai, String waktuSelesai, String pengingat) {
        this.id = id;
        this.mataKuliah = mataKuliah;
        this.ruangan = ruangan;
        this.hari = hari;
        this.waktuMulai = waktuMulai;
        this.waktuSelesai = waktuSelesai;
        this.pengingat = pengingat;
    }

    // Getter methods
    public String getId() { return id; }
    public String getMataKuliah() { return mataKuliah; }
    public String getRuangan() { return ruangan; }
    public String getHari() { return hari; }
    public String getWaktuMulai() { return waktuMulai; }
    public String getWaktuSelesai() { return waktuSelesai; }
    public String getPengingat() { return pengingat; }
}