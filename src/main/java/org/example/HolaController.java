package org.example;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController //identifica el servicio
public class HolaController {
    @GetMapping("/hola")
    public String hola(){
        return "Hola desde Spring boot";
    }

    @GetMapping("/producto")
    public Producto obtenerProducto(){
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
        p1.setId(1); p1.setName("Laptop"); p1.setPrecio(2500);

        Producto p2 = new Producto();
        p2.setId(2); p2.setName("Mouse");p2.setPrecio(25);

        Producto p3 = new Producto();
        p3.setId(3); p3.setName("Teclado"); p3.setPrecio(45);

        productos.add(p1);
        productos.add(p2);
        productos.add(p3);

        return productos;
    }

    @GetMapping("/peliculas-sql")
    public Object leerDatosDesdeSql() {
        List<Pelicula> peliculas = new ArrayList<>();
        String rutaVolumen = "/app/data/peliculas.sql";

        try {
            String contenidoSql = Files.readString(Paths.get(rutaVolumen));

            String patronRegex = "\\('(.*?)',\\s*'(.*?)',\\s*(\\d+),\\s*'(.*?)'\\)";
            Pattern pattern = Pattern.compile(patronRegex);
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

        } catch (Exception e) {
            return "Error al leer el archivo del volumen: " + e.getMessage();
        }
    }
}


