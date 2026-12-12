// E08 (robustness variant): @Column(name) overrides the column name; a field without @Column keeps the default; @Transient is not persisted.
package edgecases.e08;


@Entity
@Table(name = "containers")
class Container {

    @Id
    @Column(name = "container_id")
    private Long id;

    @Column(name = "iso_code", nullable = false, length = 4)
    private String isoCode;

    private LocalDate inspectedOn;

    @Transient
    private boolean selectedInUi;
}
