package warehouse.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table( name = "racks")
public class Rack {

    @Id
    @GeneratedValue( strategy = GenerationType.IDENTITY)
    private int id;

    private String number;
    private double capacity;

    @ManyToOne
    @JoinColumn( name = "room_id")
    private StorageRoom room;

    @OneToMany(mappedBy = "rack")
    private List<Cargo> cargos = new ArrayList<>();

    public Rack() {
    }

    public Rack(String number, double capacity, StorageRoom room) {
        this.number = number;
        this.capacity = capacity;
        this.room = room;
    }

    public Rack(int id, String number, double capacity, StorageRoom room) {
        this(number, capacity, room);
        this.id = id;
    }

    public void addCargo(Cargo cargo) {
        if (!cargos.contains(cargo)) {
            cargos.add(cargo);
            cargo.setRack(this);
        }
    }

    public void removeCargo(Cargo cargo) {
        cargos.remove(cargo);
        if (cargo.getRack() == this) {
            cargo.setRack(null);
        }
    }

    public List<Cargo> getCargos() {
        return cargos;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public double getCapacity() {
        return capacity;
    }

    public void setCapacity(double capacity) {
        this.capacity = capacity;
    }

    public StorageRoom getRoom() {
        return room;
    }

    public void setRoom(StorageRoom room) {
        this.room = room;
    }

    @Override
    public String toString() {
        return "Rack{" +
                "id=" + id +
                ", number='" + number + '\'' +
                ", capacity=" + capacity +
                ", room=" + (room != null ? room.getName() : "не назначено") +
                '}';
    }
}