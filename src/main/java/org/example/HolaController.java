package org.example;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
public class HolaController {

    private static final String RUTA_VOLUMEN = "/app/data/peliculas.sql";
    private static final String PATRON_REGEX = "\\('(.*?)',\\s*'(.*?)',\\s*(\\d+),\\s*'(.*?)'\\)";
    private static final String CABECERA_SQL = """
            -- Crear base de datos
            CREATE DATABASE IF NOT EXISTS cine;
            USE cine;
            
            -- Crear tabla de películas
            CREATE TABLE peliculas (
                id INT AUTO_INCREMENT PRIMARY KEY,
                titulo VARCHAR(100) NOT NULL,
                director VARCHAR(100),
                anio INT,
                genero VARCHAR(50)
            );
            
            -- Insertar registros de ejemplo
            INSERT INTO peliculas (titulo, director, anio, genero) VALUES
            """;

    @GetMapping("/hola")
    public String hola() {
        return "Hola desde Spring boot";
    }

    @GetMapping("/producto")
    public Producto obtenerProducto() {
        Producto p = new Producto();
        p.setId(1);
        p.setName("laptop");
        p.setPrecio(2500);
        return p;
    }

    @GetMapping("/productos")
    public List<Producto> obtenerProductos() {
        List<Producto> productos = new ArrayList<>();

        Producto p1 = new Producto();
        p1.setId(1);
        p1.setName("Laptop");
        p1.setPrecio(2500);

        Producto p2 = new Producto();
        p2.setId(2);
        p2.setName("Mouse");
        p2.setPrecio(25);

        Producto p3 = new Producto();
        p3.setId(3);
        p3.setName("Teclado");
        p3.setPrecio(45);

        productos.add(p1);
        productos.add(p2);
        productos.add(p3);

        return productos;
    }

    @GetMapping("/peliculas-sql")
    public Object leerDatosDesdeSql() {
        try {
            return cargarPeliculas();
        } catch (Exception e) {
            return "Error al leer el archivo del volumen: " + e.getMessage();
        }
    }

    @GetMapping("/peliculas")
    public ResponseEntity<?> listarPeliculas() {
        try {
            return ResponseEntity.ok(cargarPeliculas());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al leer películas: " + e.getMessage());
        }
    }

    @GetMapping("/peliculas/{id}")
    public ResponseEntity<?> obtenerPelicula(@PathVariable int id) {
        try {
            Optional<Pelicula> pelicula = buscarPorId(id);
            return pelicula.<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body("Película no encontrada con id: " + id));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al buscar película: " + e.getMessage());
        }
    }

    @PostMapping("/peliculas")
    public ResponseEntity<?> crearPelicula(@RequestBody Pelicula pelicula) {
        try {
            List<Pelicula> peliculas = cargarPeliculas();
            int nuevoId = peliculas.isEmpty() ? 1 : peliculas.get(peliculas.size() - 1).getId() + 1;
            pelicula.setId(nuevoId);
            peliculas.add(pelicula);
            guardarPeliculas(peliculas);
            return ResponseEntity.status(HttpStatus.CREATED).body(pelicula);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al crear película: " + e.getMessage());
        }
    }

    @PutMapping("/peliculas/{id}")
    public ResponseEntity<?> actualizarPelicula(@PathVariable int id, @RequestBody Pelicula peliculaActualizada) {
        try {
            List<Pelicula> peliculas = cargarPeliculas();
            int indice = buscarIndicePorId(peliculas, id);
            if (indice == -1) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Película no encontrada con id: " + id);
            }
            peliculaActualizada.setId(id);
            peliculas.set(indice, peliculaActualizada);
            guardarPeliculas(peliculas);
            return ResponseEntity.ok(peliculaActualizada);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al actualizar película: " + e.getMessage());
        }
    }

    @DeleteMapping("/peliculas/{id}")
    public ResponseEntity<?> eliminarPelicula(@PathVariable int id) {
        try {
            List<Pelicula> peliculas = cargarPeliculas();
            int indice = buscarIndicePorId(peliculas, id);
            if (indice == -1) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Película no encontrada con id: " + id);
            }
            Pelicula eliminada = peliculas.remove(indice);
            reasignarIds(peliculas);
            guardarPeliculas(peliculas);
            return ResponseEntity.ok("Película eliminada: " + eliminada.getTitulo());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al eliminar película: " + e.getMessage());
        }
    }

    private List<Pelicula> cargarPeliculas() throws Exception {
        List<Pelicula> peliculas = new ArrayList<>();
        String contenidoSql = Files.readString(Paths.get(RUTA_VOLUMEN));
        Pattern pattern = Pattern.compile(PATRON_REGEX);
        Matcher matcher = pattern.matcher(contenidoSql);

        int idAutogenerado = 1;
        while (matcher.find()) {
            Pelicula p = new Pelicula();
            p.setId(idAutogenerado++);
            p.setTitulo(matcher.group(1));
            p.setDirector(matcher.group(2));
            p.setAnio(Integer.parseInt(matcher.group(3)));
            p.setGenero(matcher.group(4));
            peliculas.add(p);
        }
        return peliculas;
    }

    private void guardarPeliculas(List<Pelicula> peliculas) throws Exception {
        StringBuilder sb = new StringBuilder(CABECERA_SQL);
        for (int i = 0; i < peliculas.size(); i++) {
            Pelicula p = peliculas.get(i);
            sb.append(String.format("('%s', '%s', %d, '%s')",
                    escaparSql(p.getTitulo()),
                    escaparSql(p.getDirector()),
                    p.getAnio(),
                    escaparSql(p.getGenero())));
            sb.append(i < peliculas.size() - 1 ? ",\n" : ";\n");
        }
        if (peliculas.isEmpty()) {
            sb.append(";\n");
        }
        Files.writeString(Paths.get(RUTA_VOLUMEN), sb.toString());
    }

    private Optional<Pelicula> buscarPorId(int id) throws Exception {
        return cargarPeliculas().stream().filter(p -> p.getId() == id).findFirst();
    }

    private int buscarIndicePorId(List<Pelicula> peliculas, int id) {
        for (int i = 0; i < peliculas.size(); i++) {
            if (peliculas.get(i).getId() == id) {
                return i;
            }
        }
        return -1;
    }

    private void reasignarIds(List<Pelicula> peliculas) {
        for (int i = 0; i < peliculas.size(); i++) {
            peliculas.get(i).setId(i + 1);
        }
    }

    private String escaparSql(String valor) {
        return valor == null ? "" : valor.replace("'", "''");
    }
}
