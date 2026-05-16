package id.edwin.tasktrek;

public class Task {
    private String id, namaTugas, matkul, deadline, prioritas, deskripsi;
    private boolean isSelesai;

    public Task() { } // Wajib untuk Firebase

    public Task(String id, String namaTugas, String matkul, String deadline,
                boolean isSelesai, String prioritas, String deskripsi) {
        this.id = id;
        this.namaTugas = namaTugas;
        this.matkul = matkul;
        this.deadline = deadline;
        this.isSelesai = isSelesai;
        this.prioritas = prioritas != null ? prioritas : "Sedang";
        this.deskripsi = deskripsi != null ? deskripsi : "";
    }

    public String getId() { return id; }
    public String getNamaTugas() { return namaTugas; }
    public String getMatkul() { return matkul; }
    public String getDeadline() { return deadline; }
    public boolean isSelesai() { return isSelesai; }
    public String getPrioritas() { return prioritas != null ? prioritas : "Sedang"; }
    public String getDeskripsi() { return deskripsi != null ? deskripsi : ""; }

    public void setSelesai(boolean selesai) { isSelesai = selesai; }
    public void setPrioritas(String prioritas) { this.prioritas = prioritas; }
    public void setDeskripsi(String deskripsi) { this.deskripsi = deskripsi; }
}