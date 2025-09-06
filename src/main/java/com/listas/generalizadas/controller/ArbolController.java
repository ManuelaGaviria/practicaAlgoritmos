package com.listas.generalizadas.controller;

import com.listas.generalizadas.service.ArbolN;
import com.listas.generalizadas.support.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/arbol")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class ArbolController {

    private final ArbolN arbol;

    public ArbolController() {
        this.arbol = new ArbolN();
    }

    @PostMapping(value = "/insertar", consumes = "application/json", produces = "application/json")
    public ResponseEntity<Map<String,Object>> insertar(@RequestBody InsertarRequest request) {
        boolean ok = arbol.insertar(request.getCedulaPadre(), request.getNombre(), request.getCedula(), request.getEdad());
        return (ok)
                ? ResponseEntity.ok(Map.of("exito", true, "mensaje", "Nodo insertado correctamente"))
                : ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("exito", false, "mensaje", "No se pudo insertar (padre no encontrado o cédula duplicada)"));
    }

    @GetMapping(value = "/imprimir", produces = MediaType.TEXT_PLAIN_VALUE)
    public String imprimir() {
        return ArbolPrinter.imprimir(arbol.getRaiz());
    }

    @GetMapping(value = "/imprimir-json", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> imprimirJson() {
        var dto = ArbolJson.toJson(arbol.getRaiz());
        if (dto == null) {
            return ResponseEntity.ok(java.util.Map.of(
                    "mensaje", "El árbol está vacío.",
                    "arbol", null
            ));
        }
        return ResponseEntity.ok(dto);
    }

    @DeleteMapping(value = "/eliminar/{cedula}", produces = "application/json")
    public ResponseEntity<Map<String, Object>> eliminar(@PathVariable int cedula) {
        boolean ok = arbol.eliminar(cedula);

        Map<String, Object> body = new HashMap<>();
        body.put("exito", ok);

        if (ok) {
            body.put("mensaje", "Eliminado con éxito.");
            // opcional: devolver representación del árbol para refrescar UI
            body.put("arbol", ArbolPrinter.imprimir(arbol.getRaiz()));
            return ResponseEntity.ok(body);
        } else {
            body.put("mensaje", "No se encontró la cédula " + cedula + " o no fue posible eliminar.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
        }
    }

    @PutMapping(value = "/actualizar", consumes = "application/json", produces = "application/json")
    public ResponseEntity<java.util.Map<String, Object>> actualizar(@RequestBody ActualizarRequest req) {
        var r = arbol.actualizar(
                req.getCedulaActual(),
                req.getNombre(),
                req.getCedula(),
                req.getEdad()
        );

        java.util.Map<String, Object> body = new java.util.LinkedHashMap<>();
        switch (r) {
            case OK -> {
                body.put("exito", true);
                body.put("mensaje", "Actualizado con éxito.");
                // opcional: devolver impresión para refrescar vista
                body.put("arbol", ArbolPrinter.imprimir(arbol.getRaiz()));
                return ResponseEntity.ok(body);
            }
            case DUPLICATE_CEDULA -> {
                body.put("exito", false);
                body.put("mensaje", "No se puede actualizar: la cédula " + req.getCedula() + " ya existe.");
                return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
            }
            case NOT_FOUND -> {
                body.put("exito", false);
                body.put("mensaje", "No se encontró la cédula " + req.getCedulaActual() + ".");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
            }
            case NO_CHANGES -> {
                body.put("exito", false);
                body.put("mensaje", "No se envió ningún cambio (nombre, cédula o edad).");
                return ResponseEntity.badRequest().body(body);
            }
        }
        body.put("exito", false);
        body.put("mensaje", "Ocurrió un error inesperado");
        return ResponseEntity.badRequest().body(body);
    }

    @GetMapping("/padre/{cedula}")
    public ResponseEntity<?> padre(@PathVariable int cedula) {
        ArbolRelations.ParentInfo info = arbol.padreDe(cedula); // ArbolN delega a ArbolRelations

        switch (info.status) {
            case ROOT:
                return ResponseEntity.ok(Map.of(
                        "mensaje", "El registro con cédula " + cedula + " es la raíz (no tiene padre)."
                ));
            case FOUND:
                // info.padre es un nodo persona (sw=0)
                return ResponseEntity.ok(Map.of(
                        "mensaje", "Padre encontrado.",
                        "padre", Map.of(
                                "nombre", info.padre.getNombre(),
                                "cedula", info.padre.getCedula(),
                                "edad", info.padre.getEdad()
                        )
                ));
            default: // NOT_FOUND
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                        "mensaje", "No se encontró la cédula " + cedula + " en el árbol."
                ));
        }
    }

    @GetMapping("/hijos/{cedula}")
    public ResponseEntity<?> hijos(@PathVariable int cedula) {
        ArbolRelations.ChildrenInfo info = arbol.hijosDe(cedula); // ArbolN delega a ArbolRelations
        return switch (info.status) {
            case NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "No se encontró la cédula " + cedula + " en el árbol."));
            case NO_CHILDREN -> ResponseEntity.ok(Map.of(
                    "mensaje", "El registro con cédula " + cedula + " no tiene hijos.",
                    "hijos", java.util.List.of()
            ));
            case FOUND -> ResponseEntity.ok(Map.of(
                    "mensaje", "Hijos encontrados.",
                    "hijos", info.hijos.stream().map(p -> Map.of(
                            "nombre", p.nombre,
                            "cedula", p.cedula,
                            "edad", p.edad
                    )).toList()
            ));
        };
    }

    @GetMapping("/hermanos/{cedula}")
    public ResponseEntity<?> hermanos(@PathVariable int cedula) {
        ArbolRelations.SiblingsInfo info = arbol.hermanosDe(cedula);
        return switch (info.status) {
            case NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "No se encontró la cédula " + cedula + " en el árbol."));
            case ROOT -> ResponseEntity.ok(Map.of(
                    "mensaje", "La cédula " + cedula + " es la raíz: no tiene hermanos.",
                    "hermanos", java.util.List.of()
            ));
            case NO_SIBLINGS -> ResponseEntity.ok(Map.of(
                    "mensaje", "No tiene hermanos.",
                    "hermanos", java.util.List.of()
            ));
            case FOUND -> ResponseEntity.ok(Map.of(
                    "mensaje", "Hermanos encontrados.",
                    "hermanos", info.hermanos.stream().map(p -> Map.of(
                            "nombre", p.nombre,
                            "cedula", p.cedula,
                            "edad", p.edad
                    )).toList()
            ));
        };
    }

    @GetMapping("/ancestros/{cedula}")
    public ResponseEntity<?> ancestros(@PathVariable int cedula) {
        ArbolRelations.AncestorsInfo info = arbol.ancestrosDe(cedula);
        return switch (info.status) {
            case NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "No se encontró la cédula " + cedula + " en el árbol."));
            case ROOT -> ResponseEntity.ok(Map.of(
                    "mensaje", "La cédula " + cedula + " es la raíz: no tiene ancestros.",
                    "ancestros", java.util.List.of()
            ));
            case FOUND -> ResponseEntity.ok(Map.of(
                    "mensaje", "Ancestros encontrados (padre → ... → raíz).",
                    "ancestros", info.ancestros.stream().map(p -> Map.of(
                            "nombre", p.nombre,
                            "cedula", p.cedula,
                            "edad", p.edad
                    )).toList()
            ));
        };
    }

    @GetMapping("/descendientes/{cedula}")
    public ResponseEntity<?> descendientes(@PathVariable int cedula) {
        ArbolRelations.DescendantsInfo info = arbol.descendientesDe(cedula);
        return switch (info.status) {
            case NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "No se encontró la cédula " + cedula + " en el árbol."));
            case NO_DESCENDANTS -> ResponseEntity.ok(Map.of(
                    "mensaje", "El registro con cédula " + cedula + " no tiene descendientes.",
                    "descendientes", java.util.List.of()
            ));
            case FOUND -> ResponseEntity.ok(Map.of(
                    "mensaje", "Descendientes encontrados (preorden).",
                    "descendientes", info.descendientes.stream().map(d -> Map.of(
                            "nombre", d.nombre,
                            "cedula", d.cedula,
                            "edad", d.edad,
                            "nivel", d.nivel,
                            "padreCedula", d.padreCedula,
                            "padreNombre", d.padreNombre
                    )).toList()
            ));
        };
    }

    @GetMapping("/max-grado")
    public ResponseEntity<?> maxGrado() {
        ArbolStats.MaxDegreeAllInfo info = arbol.nodosConMayorGrado();
        if (info.status == ArbolStats.MaxDegreeAllInfo.Status.EMPTY) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "El árbol está vacío."));
        }
        return ResponseEntity.ok(Map.of(
                "mensaje", "Nodos con mayor grado (empatados).",
                "grado", info.grado,
                "nodos", info.nodos.stream().map(p -> Map.of(
                        "nombre", p.nombre,
                        "cedula", p.cedula,
                        "edad", p.edad
                )).toList()
        ));
    }

    @GetMapping("/max-nivel")
    public ResponseEntity<?> maxNivel(@RequestParam(name = "modo", defaultValue = "edges") String modo) {
        // modo=edges -> raíz=0; modo=levels -> raíz=1 (presentación)
        boolean niveles = "levels".equalsIgnoreCase(modo);
        ArbolStats.MaxLevelInfo info = arbol.nodosConMayorNivel();
        if (info.status == ArbolStats.MaxLevelInfo.Status.EMPTY) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "El árbol está vacío."));
        }
        int nivelMostrar = niveles ? info.nivel + 1 : info.nivel;
        return ResponseEntity.ok(Map.of(
                "mensaje", niveles ? "Nodos más profundos (raíz = 1)." : "Nodos más profundos (raíz = 0).",
                "nivel", nivelMostrar,
                "nodos", info.nodos.stream().map(p -> Map.of(
                        "nombre", p.nombre,
                        "cedula", p.cedula,
                        "edad", p.edad
                )).toList()
        ));
    }

    @GetMapping("/altura")
    public ResponseEntity<?> altura(@RequestParam(name = "modo", defaultValue = "edges") String modo) {
        boolean niveles = "levels".equalsIgnoreCase(modo);
        ArbolStats.HeightInfo info = arbol.alturaArbol(niveles);
        if (info.status == ArbolStats.HeightInfo.Status.EMPTY) {
            return ResponseEntity.ok(Map.of(
                    "mensaje", "El árbol está vacío.",
                    "modo", niveles ? "levels" : "edges",
                    "altura", info.altura
            ));
        }
        return ResponseEntity.ok(Map.of(
                "mensaje", niveles ? "Altura total por niveles (raíz = 1)." :
                        "Altura total por aristas (raíz = 0).",
                "modo", niveles ? "levels" : "edges",
                "altura", info.altura
        ));
    }

    @GetMapping("/nivel/{cedula}")
    public ResponseEntity<?> nivel(@PathVariable int cedula) {
        var info = arbol.nivelDe(cedula);
        return switch (info.status) {
            case EMPTY -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "El árbol está vacío."));
            case NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "No se encontró la cédula " + cedula + " en el árbol."));
            case FOUND -> ResponseEntity.ok(Map.of(
                    "mensaje", "Nivel encontrado (raíz = 1).",
                    "nivel", info.nivel,
                    "persona", Map.of(
                            "nombre", info.persona.nombre,
                            "cedula", info.persona.cedula,
                            "edad", info.persona.edad
                    )
            ));
        };
    }

    @GetMapping("/registros-nivel/{nivel}")
    public ResponseEntity<?> registrosPorNivel(@PathVariable int nivel) {
        ArbolStats.LevelRecordsInfo info = arbol.registrosPorNivel(nivel); // ArbolN -> ArbolStats

        return switch (info.status) {
            case EMPTY -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(java.util.Map.of(
                            "mensaje", "El árbol está vacío.",
                            "nivel", nivel,
                            "registros", java.util.List.of()
                    ));
            case BAD_LEVEL -> ResponseEntity.badRequest()
                    .body(java.util.Map.of(
                            "mensaje", "El nivel debe ser >= 1.",
                            "nivel", nivel
                    ));
            case NO_RECORDS -> ResponseEntity.ok(java.util.Map.of(
                    "mensaje", "No hay registros en el nivel especificado.",
                    "nivel", nivel,
                    "registros", java.util.List.of()
            ));
            case FOUND -> ResponseEntity.ok(java.util.Map.of(
                    "mensaje", "Registros encontrados en el nivel " + nivel + ".",
                    "nivel", nivel,
                    "registros", info.registros.stream().map(p -> java.util.Map.of(
                            "nombre", p.nombre,
                            "cedula", p.cedula,
                            "edad", p.edad
                    )).toList()
            ));
        };
    }

    @DeleteMapping("/eliminar-nivel/{nivel}")
    public ResponseEntity<Map<String, Object>> eliminarNivel(@PathVariable int nivel) {
        ArbolLevels.LevelDeletionInfo info = arbol.eliminarNivel(nivel);
        return switch (info.status) {
            case EMPTY -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of(
                            "status", "EMPTY",
                            "mensaje", "El árbol está vacío.",
                            "nivel", nivel
                    )
            );
            case BAD_LEVEL -> ResponseEntity.badRequest().body(
                    Map.of(
                            "status", "BAD_LEVEL",
                            "mensaje", "El nivel debe ser >= 1.",
                            "nivel", nivel
                    )
            );
            case NO_CHANGES -> ResponseEntity.ok(
                    Map.of(
                            "status", "NO_CHANGES",
                            "mensaje", "No había nodos en ese nivel (sin cambios).",
                            "nivel", nivel,
                            "eliminados", 0,
                            "promovidos", 0
                    )
            );
            case OK -> ResponseEntity.ok(
                    Map.of(
                            "status", "OK",
                            "mensaje", "Nivel eliminado correctamente.",
                            "nivel", nivel,
                            "eliminados", info.eliminados,
                            "promovidos", info.promovidos
                    )
            );
        };
    }

    @GetMapping(value = "/personas", produces = "application/json")
    public ResponseEntity<?> listarPersonas() {
        var personas = arbol.listarPersonasConPadre();

        var lista = personas.stream().map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.cedula);            // value para tu <Select />
            m.put("nombre", p.nombre);
            m.put("cedula", p.cedula);
            m.put("edad", p.edad);
            m.put("cedulaPadre", p.padreCedula);   // puede ser null (raíz)
            m.put("nombrePadre", p.padreNombre);   // puede ser null (raíz)
            return m;
        }).toList();

        return ResponseEntity.ok(Map.of(
                "exito", true,
                "total", lista.size(),
                "lista", lista
        ));
    }

    private void imprimirRec(com.listas.generalizadas.model.Nodo r, int nivel, StringBuilder sb) {
        if (r == null) return;

        if (r.getSw() == 0) {
            sb.append("  ".repeat(nivel))
                    .append("- ").append(r.getNombre())
                    .append(" [ced=").append(r.getCedula())
                    .append(", edad=").append(r.getEdad()).append("]\n");
        } else {
            sb.append("  ".repeat(nivel)).append("(sublista)\n");
        }

        if (r.getLigaLista() != null) {
            imprimirRec(r.getLigaLista(), nivel + 1, sb);
        }
        imprimirRec(r.getLiga(), nivel, sb);
    }
}
