package warehouse.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.OneToMany;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table( name = "storage_rooms")
public class StorageRoom {

    @Id
    @GeneratedValue( strategy = GenerationType.IDENTITY)
    private int id;

    private String name;
    private double capacity;

    @OneToMany( mappedBy = "room")
    private List<Rack> racks = new ArrayList<>();

    public StorageRoom() {
    }

    public StorageRoom(String name, double capacity) {
        this.name = name;
        this.capacity = capacity;
    }

    public StorageRoom(int id, String name, double capacity) {
        this(name, capacity);
        this.id = id;
    }

    public void addRack(Rack rack) {
        if (!racks.contains(rack)) {
            racks.add(rack);
            rack.setRoom(this);
        }
    }

    public void removeRack(Rack rack) {
        racks.remove(rack);
        if (rack.getRoom() == this) {
            rack.setRoom(null);
        }
    }

    public List<Rack> getRacks() {
        return racks;
    }

    public double getCapacity() {
        return capacity;
    }

    public void setCapacity(double capacity) {
        this.capacity = capacity;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    @Override
    public String toString() {
        return "StorageRoom{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", capacity=" + capacity +
                '}';
    }
}