package warehouse.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "contracts")
public class Contract {

    @Id
    @GeneratedValue( strategy = GenerationType.IDENTITY)
    private int id;

    private String number;
    private LocalDate startDate;
    private LocalDate endDate;

    @ManyToOne
    @JoinColumn( name = "company_id")
    private Company company;

    @OneToMany (mappedBy = "contract")
    private List<Cargo> cargos = new ArrayList<>();

    public Contract() {
    }

    public Contract(String number, LocalDate startDate,
                    LocalDate endDate, Company company) {
        this.number = number;
        this.startDate = startDate;
        this.endDate = endDate;
        this.company = company;
    }

    public Contract(int id, String number, LocalDate startDate,
                    LocalDate endDate, Company company) {
        this(number, startDate, endDate, company);
        this.id = id;
    }

    public void addCargo(Cargo cargo) {
        if (!cargos.contains(cargo)) {
            cargos.add(cargo);
            cargo.setContract(this);
        }
    }

    public void removeCargo(Cargo cargo) {
        cargos.remove(cargo);
        if (cargo.getContract() == this) {
            cargo.setContract(null);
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

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public Company getCompany() {
        return company;
    }

    public void setCompany(Company company) {
        this.company = company;
    }

    @Override
    public String toString() {
        return "Contract{" +
                "id=" + id +
                ", number='" + number + '\'' +
                ", startDate=" + startDate +
                ", endDate=" + endDate +
                ", company=" + company +
                '}';
    }
}