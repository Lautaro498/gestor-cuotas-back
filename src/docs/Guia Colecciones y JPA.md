# Guía Completa de Colecciones en Java y JPA: Collection, List y Set

El *Java Collections Framework* proporciona una arquitectura unificada para representar y manipular colecciones de datos. Comprender las diferencias entre sus interfaces básicas y sus implementaciones concretas es fundamental para escribir código eficiente y evitar errores comunes de persistencia con JPA y Hibernate.

---

## 1. Jerarquía del Java Collections Framework

Todas las colecciones principales derivan de la interfaz raíz `java.lang.Iterable<E>`.

```
                        java.lang.Iterable<E>
                                 │
                        java.lang.Collection<E>
                                 │
       ┌─────────────────────────┼─────────────────────────┐
       ▼                         ▼                         ▼
  java.util.List<E>       java.util.Set<E>        java.util.Queue<E>
  (Secuencia indexada)    (Conjunto único)        (Colas de procesamiento)
```

> **Nota sobre `Map`:** La interfaz `java.util.Map<K,V>` forma parte del framework de colecciones, pero **no** hereda de `Collection<E>` porque maneja pares clave-valor en lugar de elementos individuales.

---

## 2. Comparativa Directa entre Interfaces

| Característica | `Collection<E>` | `List<E>` | `Set<E>` |
| :--- | :--- | :--- | :--- |
| **Concepto** | Contrato base genérico | Secuencia ordenada por posición | Conjunto matemático de elementos únicos |
| **Duplicados** | Depende de la implementación | **Permitidos** | **Prohibidos** (valida vía `equals()` y `hashCode()`) |
| **Acceso por índice** | No (`get(i)` no existe) | **Sí** (`lista.get(0)`) | No |
| **Orden de inserción** | No garantizado | **Sí se preserva** | Depende de la clase concreta |
| **Costo `contains(obj)`**| $O(n)$ en promedio | $O(n)$ (recorrido lineal) | $O(1)$ en `HashSet` / $O(\log n)$ en `TreeSet` |
| **Uso principal** | Parámetros genéricos | Secuencias ordenadas o con repetición | Colecciones únicas, filtros y relaciones JPA |

---

## 3. Implementaciones Concretas y Rendimiento

Las interfaces no se pueden instanciar directamente (`new List()` es inválido). Es necesario seleccionar una clase concreta según el caso de uso:

### 3.1 Implementaciones de `List`

1. **`ArrayList<E>`**
   * **Estructura:** Basado en un arreglo dinámico internamente.
   * **Rendimiento:** Acceso directo por índice (`get(i)`) en tiempo constante $O(1)$. Búsqueda o inserción/eliminación en el medio en $O(n)$ debido al desplazamiento de elementos.
   * **Uso:** Opción por defecto para el 95% de los casos donde se necesita una lista.

2. **`LinkedList<E>`**
   * **Estructura:** Lista doblemente enlazada (cada nodo apunta al anterior y al siguiente).
   * **Rendimiento:** Inserción o eliminación en los extremos en $O(1)$. Acceso por índice `get(i)` lento ($O(n)$) ya que requiere recorrer los nodos uno a uno.
   * **Uso:** Caso de uso como cola/pila doble (`Deque`), raro para listas de uso general.

### 3.2 Implementaciones de `Set`

1. **`HashSet<E>`**
   * **Estructura:** Basado en una tabla Hash (`HashMap` interno).
   * **Rendimiento:** Búsqueda (`contains`), inserción y borrado en tiempo constante $O(1)$ promedio.
   * **Orden:** **No garantiza ningún orden** de iteración.

2. **`LinkedHashSet<E>`**
   * **Estructura:** Tabla Hash combinada con una lista doblemente enlazada.
   * **Rendimiento:** Mantiene la velocidad $O(1)$ de `HashSet`.
   * **Orden:** **Preserva el orden exacto de inserción** de los elementos.

3. **`TreeSet<E>`**
   * **Estructura:** Basado en un árbol Rojo-Negro (Auto-balanceado).
   * **Rendimiento:** Operaciones principales en $O(\log n)$.
   * **Orden:** Elementos **ordenados automáticamente** según su orden natural (`Comparable`) o un `Comparator` personalizado. No admite elementos `null`.

---

## 4. Impacto y Comportamiento en JPA / Hibernate

El tipo de colección elegido para relaciones `@OneToMany` y `@ManyToMany` modifica el comportamiento interno del motor de ORM:

### 4.1 Evitar la `MultipleBagFetchException`
En JPA, un `List<E>` sin la anotación `@OrderColumn` es tratado como un *Bag* (colección desordenada que permite duplicados). Si se intenta realizar un `FETCH JOIN` en una consulta JPQL sobre dos relaciones de tipo `List`, Hibernate lanza una `MultipleBagFetchException`.
* **Solución:** Mapear las colecciones secundarias como `Set<E>` en lugar de `List<E>`.

### 4.2 Eficiencia en Eliminación de Relaciones
Al eliminar una entidad de un `List` en una relación `@ManyToMany`, Hibernate suele ejecutar un `DELETE` completo de la tabla intermedia y volver a insertar los registros restantes. Con un `Set`, Hibernate identifica exactamente qué fila eliminar y ejecuta un solo instrucción `DELETE` puntual.

### 4.3 Contrato de `equals()` y `hashCode()` en Entidades
Dado que `HashSet` determina la unicidad utilizando `hashCode()` y `equals()`, es fundamental definir estos métodos correctamente en las entidades JPA:

* **El problema de las claves autogeneradas:** Si `equals()` depende únicamente del atributo `@Id`, antes de persistir la entidad el ID será `null`. Si dos instancias nuevas se agregan a un `Set`, se considerarán idénticas o cambiarán su código Hash al asignarse el ID en la base de datos, corrompiendo la estructura interna del `HashSet`.
* **Práctica recomendada para JPA:** Utilizar una clave natural compuesta (como en `Cuota`) o implementar un `hashCode()` constante basado en la clase de la entidad:

```java
@Override
public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Cuota)) return false;
    Cuota cuota = (Cuota) o;
    return id != null && id.equals(cuota.getId());
}

@Override
public int hashCode() {
    return getClass().hashCode(); // Hash code constante evita inconsistencias en HashSet tras persistir
}
```

---

## 5. Regla de Oro en Programación de Interfaces

Declare siempre las variables, atributos y retornos utilizando la **interfaz**, e instancie la **clase concreta**:

```java
// RECOMENDADO: Programación hacia interfaces
private Set<Pago> pagos = new HashSet<>();
private List<Alumno> alumnos = new ArrayList<>();

public Set<Pago> getPagos() {
    return this.pagos;
}

// NO RECOMENDADO: Acoplamiento a la implementación concreta
private HashSet<Pago> pagos = new HashSet<>();
```

Esto permite cambiar la implementación subyacente (por ejemplo, cambiar de `HashSet` a `LinkedHashSet`) sin modificar los métodos consumidores ni romper las firmas del código.