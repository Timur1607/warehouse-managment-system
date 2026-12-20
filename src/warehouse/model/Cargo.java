package warehouse.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;

@Entity
@Table(name = "cargos")
public class Cargo {

    @Id
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private int id;

    private String name;
    private int quantity;
    private double volume;

    @ManyToOne
    @JoinColumn (name = "contract_id")
    private Contract contract;

    @ManyToOne
    @JoinColumn (name = "rack_id")
    private Rack rack;

    @ManyToOne
    @JoinColumn (name = "cargo_type_id")
    private CargoType type;

    public Cargo() {
    }

    public Cargo(String name, int quantity, double volume,
                 Contract contract, Rack rack, CargoType type) {
        this.name = name;
        this.quantity = quantity;
        this.volume = volume;
        this.contract = contract;
        this.rack = rack;
        this.type = type;
    }

    public Cargo(int id, String name, int quantity, double volume,
                 Contract contract, Rack rack, CargoType type) {
        this(name, quantity, volume, contract, rack, type);
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getVolume() {
        return volume;
    }

    public void setVolume(double volume) {
        this.volume = volume;
    }

    public Contract getContract() {
        return contract;
    }

    public void setContract(Contract contract) {
        this.contract = contract;
    }

    public Rack getRack() {
        return rack;
    }

    public void setRack(Rack rack) {
        this.rack = rack;
    }

    public CargoType getType() {
        return type;
    }

    public void setType(CargoType type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return "Cargo{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", quantity=" + quantity +
                ", volume=" + volume +
                ", contract=" +
                (contract != null ? contract.getNumber() : "не назначен") +
                ", rack=" +
                (rack != null ? rack.getNumber() : "не назначен") +
                ", type=" +
                (type != null ? type.getName() : "не назначен") +
                '}';
    }
}