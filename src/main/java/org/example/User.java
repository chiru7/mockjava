package org.example;

public class User {
    private final String id;
    private final String name;
    private final String registeredAt;
    private final Age age;

    public User(String id, String name, String registeredAt) {
        this.id = id;
        this.name = name;
        this.registeredAt = registeredAt;
        this.age = new Age(10);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getRegisteredAt() { return registeredAt; }
    public String valueOfAge() { return String.valueOf(age.getYears()); }

}
