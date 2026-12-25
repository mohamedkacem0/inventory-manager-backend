package inventory_manager;

import inventory_manager.model.Categoria;
import inventory_manager.model.Producto;
import inventory_manager.model.Usuario;
import inventory_manager.repository.CategoriaRepository;
import inventory_manager.repository.ProductoRepository;
import inventory_manager.repository.UsuarioRepository;
import inventory_manager.security.JwtUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Llama a la API por HTTP, igual que el navegador, para comprobar el código de cada error.
 * Necesita el PostgreSQL local, como contextLoads. Borra al final los datos que crea.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiErrorsTests {

    private static final String EMAIL = "api-errors-test@example.com";

    @LocalServerPort private int port;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private ProductoRepository productos;
    @Autowired private CategoriaRepository categorias;
    @Autowired private JwtUtil jwtUtil;

    private Usuario usuario;
    private Categoria categoria;
    private Producto producto;
    private String token;

    @BeforeEach
    void crearDatos() {
        usuario = new Usuario();
        usuario.setNombre("Test");
        usuario.setEmail(EMAIL);
        usuario.setPassword("no-se-usa");
        usuario.setRol("USER");
        usuario = usuarios.save(usuario);
        token = jwtUtil.generateToken(EMAIL, "USER");

        categoria = new Categoria();
        categoria.setNombre("Oficina");
        categoria = categorias.save(categoria);

        producto = new Producto();
        producto.setNombre("Teclado");
        producto.setStock(3);
        producto.setPrecio(25.5);
        producto.setCategoria(categoria);
        producto = productos.save(producto);
    }

    @AfterEach
    void borrarDatos() {
        productos.deleteById(producto.getId());
        categorias.deleteById(categoria.getId());
        usuarios.deleteById(usuario.getId());
    }

    @Test
    void sinTokenDevuelve401() throws Exception {
        assertEquals(401, llamar("GET", "/api/productos", null, null).statusCode());
    }

    @Test
    void parametroIncorrectoDevuelve400YNo403() throws Exception {
        assertEquals(400, llamar("GET", "/api/productos?categoriaId=abc", null, token).statusCode());
    }

    @Test
    void datosIncorrectosDevuelven400() throws Exception {
        String largo = "a".repeat(256);
        for (String json : new String[] {
                "{\"stock\":1,\"precio\":1}",
                "{\"nombre\":\"" + largo + "\",\"stock\":1,\"precio\":1}",
                "{\"nombre\":\"X\",\"stock\":-1,\"precio\":1}",
                "{\"nombre\":\"X\",\"stock\":1}" }) {
            HttpResponse<String> res = llamar("POST", "/api/productos", json, token);
            assertEquals(400, res.statusCode(), json);
            assertTrue(res.body().contains("error"));
        }
        assertEquals(400, llamar("POST", "/api/categorias", "{\"nombre\":\" \"}", token).statusCode());
    }

    @Test
    void contrasenaDemasiadoLargaDevuelve400() throws Exception {
        String json = "{\"nombre\":\"X\",\"email\":\"largo-test@example.com\",\"password\":\"" + "a".repeat(73) + "\"}";
        assertEquals(400, llamar("POST", "/api/auth/register", json, null).statusCode());
    }

    @Test
    void postConIdNoSobrescribeOtroProducto() throws Exception {
        long antes = productos.count();
        String json = "{\"id\":" + producto.getId() + ",\"nombre\":\"Otro\",\"stock\":1,\"precio\":1}";
        HttpResponse<String> res = llamar("POST", "/api/productos", json, token);

        assertEquals(201, res.statusCode());
        assertEquals("Teclado", productos.findById(producto.getId()).orElseThrow().getNombre());
        assertEquals(antes + 1, productos.count());

        String id = res.body().replaceAll(".*\"id\":(\\d+).*", "$1");
        productos.deleteById(Long.valueOf(id));
    }

    @Test
    void putSinCategoriaQuitaLaCategoria() throws Exception {
        String json = "{\"nombre\":\"Teclado\",\"stock\":3,\"precio\":25.5,\"categoria\":null}";
        assertEquals(200, llamar("PUT", "/api/productos/" + producto.getId(), json, token).statusCode());
        assertNull(productos.findById(producto.getId()).orElseThrow().getCategoria());
    }

    @Test
    void losDosFiltrosSeAplicanJuntos() throws Exception {
        String url = "/api/productos?categoriaId=" + categoria.getId() + "&stockMenorQue=";
        assertEquals("[]", llamar("GET", url + "3", null, token).body());
        assertTrue(llamar("GET", url + "4", null, token).body().contains("Teclado"));
    }

    private HttpResponse<String> llamar(String metodo, String ruta, String json, String token) throws Exception {
        var peticion = HttpRequest.newBuilder(URI.create("http://localhost:" + port + ruta))
                .header("Content-Type", "application/json")
                .method(metodo, json == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json));
        if (token != null) {
            peticion.header("Authorization", "Bearer " + token);
        }
        return HttpClient.newHttpClient().send(peticion.build(), HttpResponse.BodyHandlers.ofString());
    }
}
