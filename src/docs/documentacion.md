Patrón de diseño fundamental y altamente recomendado en el desarrollo con ORMs (como Hibernate): el uso de Claves Sustitutas (Surrogate Keys).

Utilizar un id numérico autogenerado en lugar de una Clave Natural (como el anio o un DNI) es la práctica estándar porque simplifica la creación de claves foráneas, acelera los joins en la base de datos y, como bien notaste, hace que tus clases genéricas (como tu ServletGenerico que usa setId()) funcionen sin necesidad de reescribir la lógica para soportar claves compuestas.

Para configurar esto en JPA, marcas tu nuevo id como la clave primaria y configuras tu campo anio para que la base de datos garantice la unicidad de forma estricta.

    @Entity
    @Table(name = "anios_lectivos")
    public class AnioLectivo implements EntityInterface { // Tu interfaz genérica

        // El identificador único para JPA, relaciones y para tu ServletGenerico
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Integer id;
    
        // Tu antigua clave primaria, ahora tratada como una clave de negocio única
        // updatable = false asegura que nadie pueda cambiar el año una vez creado
        @Column(name = "anio", unique = true, nullable = false, updatable = false)
        private Integer anio;



-------------
