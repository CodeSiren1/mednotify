package com.example.mednotify;

public class Medicine {
    private int id;
    private String name;
    private String dosage;
    private String time;

    public Medicine(int id, String name, String dosage, String time) {
        this.id = id;
        this.name = name;
        this.dosage = dosage;
        this.time = time;
    }

    public Medicine(String name, String dosage, String time) {
        this.name = name;
        this.dosage = dosage;
        this.time = time;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getDosage() { return dosage; }
    public String getTime() { return time; }
}