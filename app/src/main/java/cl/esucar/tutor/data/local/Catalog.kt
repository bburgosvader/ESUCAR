package cl.esucar.tutor.data.local

import cl.esucar.tutor.domain.model.EventoAcademico
import cl.esucar.tutor.domain.model.Faq
import cl.esucar.tutor.domain.model.Stage
import java.time.LocalDate

/**
 * Contenido académico de la app, tomado del material oficial de ESUCAR:
 * - Programas de asignatura: Trabajo de Título I (ESU-19-02, anteproyecto), Trabajo de Título I
 *   (ESU-20-03, estudio de caso) y Trabajo de Título II (ESU-20-04, investigación y defensa). En la app
 *   se presentan como Trabajo de Título I, II y III, en el orden en que el estudiante los cursa.
 * - Calendario de actividades académicas 2026 (fechas de estados de avance, informes y defensas).
 * - Guía metodológica para Trabajo de Título: preguntas frecuentes por capítulo (ver [faqsGuia]).
 * Los criterios de cada hito son una versión simplificada de la guía; el profesor guía puede editarlos.
 */
object Catalog {
    /** Nombre de cada asignatura; la posición coincide con [Stage.course] (1, 2 y 3). */
    val cursos = listOf(
        "Trabajo de Título I · Anteproyecto",
        "Trabajo de Título II · Estudio de caso",
        "Trabajo de Título III · Informe final y defensa",
    )

    val stages = listOf(
        // ---------- Trabajo de Título I · Anteproyecto (programa ESU-19-02, segundo semestre 2026) ----------
        Stage("problema", 1, "Anteproyecto I: problema de investigación",
            "Identifica una problemática policial investigable y delimítala: qué, quiénes, dónde y cuándo.",
            "Estado de avance · Anteproyecto I (25 % de la nota de Trabajo de Título I).\n" +
                "Documento con antecedentes del problema con evidencia citada, descripción del problema, delimitación " +
                "(qué, quiénes, dónde y cuándo) y análisis de viabilidad. Citas y referencias en norma APA 7.ª edición. " +
                "Extensión y formato según la pauta del profesor guía.",
            listOf("Elige una problemática frecuente de tu repartición o unidad policial y distingue el tema del problema.",
                "Reúne antecedentes recientes (de 5 a 10 años) que demuestren que el problema existe: cifras, estudios o normativa.",
                "Identifica el vacío de conocimiento: qué no se sabe aún sobre el problema.",
                "Delimita el fenómeno: qué se estudia, en quiénes, dónde y en qué período.",
                "Comprueba la viabilidad: acceso a los datos, permisos institucionales, tiempo y recursos.",
                "Revisa que el texto no incluya datos personales ni información operativa sensible."),
            listOf("El problema es concreto y se distingue claramente del tema",
                "Los antecedentes demuestran el problema con evidencia citada en APA 7",
                "La delimitación precisa qué, quiénes, dónde y cuándo",
                "El problema es viable con el tiempo y los recursos disponibles"),
            LocalDate.of(2026, 8, 28)),
        Stage("objetivos", 1, "Anteproyecto II: pregunta, objetivos y justificación",
            "Formula la pregunta de investigación, el objetivo general, los objetivos específicos y la justificación.",
            "Estado de avance · Anteproyecto II (25 % de la nota de Trabajo de Título I).\n" +
                "Documento con pregunta general y preguntas específicas, objetivo general y de 3 a 5 objetivos específicos, " +
                "justificación (relevancia operativa, administrativa, institucional y social) y matriz de consistencia. " +
                "Citas en norma APA 7.ª edición.",
            listOf("Redacta la pregunta general indicando qué se estudia, en quiénes, dónde y cuándo.",
                "Formula un único objetivo general con un verbo en infinitivo alineado a la pregunta.",
                "Define entre 3 y 5 objetivos específicos que, sumados, cumplan el objetivo general.",
                "Evita verbos operativos o no verificables, como «aplicar una encuesta», «conocer» o «mejorar».",
                "Justifica con conveniencia, relevancia social, implicancias prácticas, valor teórico y utilidad metodológica.",
                "Construye la matriz de consistencia: problema, preguntas, objetivos y variables o categorías."),
            listOf("La pregunta incluye fenómeno, población, contexto y período",
                "El objetivo general es único y responde a la pregunta",
                "Los objetivos específicos son verificables y suman el general",
                "El verbo de los objetivos corresponde al alcance del estudio",
                "La justificación explica para qué sirve el estudio y a quién beneficia"),
            LocalDate.of(2026, 10, 2)),
        Stage("anteproyecto", 1, "Informe y defensa del anteproyecto",
            "Integra el anteproyecto con su marco conceptual inicial y prepara su defensa.",
            "Evaluación final · Informe del anteproyecto (40 %) y defensa del anteproyecto (10 %) de Trabajo de Título I.\n" +
                "Informe con planteamiento del problema, preguntas, objetivos, justificación, marco conceptual inicial " +
                "(conceptos clave definidos con fuentes confiables) y referencias en norma APA 7.ª edición. " +
                "La fecha de la defensa la informa el profesor guía.",
            listOf("Selecciona fuentes confiables: bases académicas, repositorios de tesis, normativa institucional y legal, y organismos oficiales.",
                "Registra lo que lees en una matriz bibliográfica: autor, año, objetivo, metodología, resultados y aporte.",
                "Haz un mapeo conceptual del problema con nubes de palabras, esquemas o matrices.",
                "Define cada concepto clave comparando dos o tres autores y elige la definición que usarás.",
                "Verifica que cada cita tenga su referencia en APA 7 y que cada referencia esté citada.",
                "Ensaya la defensa: problema, objetivos, justificación y conceptos centrales."),
            listOf("El anteproyecto es coherente entre problema, preguntas y objetivos",
                "Los conceptos clave están definidos con fuentes confiables",
                "Las citas y referencias cumplen la norma APA 7.ª edición",
                "La defensa explica el problema y justifica las decisiones tomadas"),
            LocalDate.of(2026, 11, 6)),

        // ---------- Trabajo de Título II · Estudio de caso (programa ESU-20-03, primer semestre 2026) ----------
        Stage("caso", 2, "Primera parcial: planteamiento del caso",
            "Convierte una situación real en un caso de estudio y plantea el problema, las preguntas y la unidad de análisis.",
            "Estado de avance · Primera parcial (30 % de la nota de Trabajo de Título II).\n" +
                "Documento con el modelo y tipo de caso elegido, planteamiento del problema (objetivos, delimitación, " +
                "preguntas, justificación y viabilidad), proposiciones o hipótesis, unidad o unidades de análisis y " +
                "contexto del caso. Citas en norma APA 7.ª edición.",
            listOf("Elige el modelo de estudio de caso: centrado en el análisis, en la aplicación de principios y normas legales o en la resolución de situaciones.",
                "Define el tipo de caso (de valores, incidente, solución razonada, búsqueda real o temático) y explica por qué lo es.",
                "Plantea el problema: objetivos, delimitación, preguntas de investigación y relación entre variables.",
                "Justifica el caso por conveniencia, relevancia, implicancias prácticas, valor teórico y utilidad metodológica.",
                "Analiza la viabilidad: acceso a la información, permisos, tiempo y recursos.",
                "Formula proposiciones o hipótesis y define la unidad de análisis y su contexto."),
            listOf("La situación se convierte en un caso de estudio pertinente",
                "El planteamiento incluye objetivos, preguntas y delimitación",
                "La justificación y la viabilidad están argumentadas",
                "La unidad de análisis y el contexto del caso están definidos"),
            LocalDate.of(2026, 4, 24)),
        Stage("datos", 2, "Segunda parcial: fuentes e instrumentos",
            "Define las fuentes de información y los instrumentos de recolección, y cómo se vinculan los datos con tus preguntas.",
            "Estado de avance · Segunda parcial (30 % de la nota de Trabajo de Título II).\n" +
                "Documento con fuentes de información, técnicas e instrumentos de recolección, lógica que vincula los " +
                "datos con las preguntas y proposiciones, y resguardos éticos. Fuentes citadas en norma APA 7.ª edición; " +
                "instrumentos en anexos.",
            listOf("Identifica las fuentes de información del caso: documentos, personas y registros institucionales.",
                "Elige la técnica (entrevista, observación, análisis documental o encuesta) y su instrumento.",
                "Construye el instrumento a partir de los objetivos con una matriz de correspondencia.",
                "Valida el instrumento con juicio de expertos o una prueba piloto.",
                "Explica cómo cada dato responde a una pregunta o proposición del caso.",
                "Describe el consentimiento informado, la confidencialidad y el resguardo de los datos."),
            listOf("Las fuentes son confiables y pertinentes al caso",
                "La técnica y el instrumento son coherentes con los objetivos",
                "Se explica la lógica que vincula datos, preguntas y proposiciones",
                "Los resguardos éticos están descritos"),
            LocalDate.of(2026, 5, 29)),
        Stage("analisis", 2, "Evaluación final: análisis y reporte del caso",
            "Analiza la información, interpreta los datos con criterios explícitos y redacta el reporte del caso.",
            "Evaluación final (40 % de la nota de Trabajo de Título II).\n" +
                "Reporte del caso con planteamiento, fuentes e instrumentos, análisis de toda la información, criterios " +
                "de interpretación e inferencias, resultados y conclusiones del caso. Referencias en norma APA 7.ª edición.",
            listOf("Prepara la información: revisa registros incompletos y transcribe o codifica los datos.",
                "Analiza toda la información siguiendo tus preguntas y proposiciones.",
                "Declara los criterios con que interpretas los datos antes de hacer inferencias.",
                "Distingue lo que muestran los datos de tu interpretación.",
                "Redacta el reporte del caso con los resultados ordenados por objetivo.",
                "Reflexiona críticamente sobre el proceso y las limitaciones del caso."),
            listOf("El análisis abarca toda la información recolectada",
                "Los criterios de interpretación son explícitos y coherentes",
                "Las inferencias se sostienen en los datos",
                "El reporte del caso es claro y responde a los objetivos"),
            LocalDate.of(2026, 6, 19)),

        // ---------- Trabajo de Título III · Informe final y defensa (programa ESU-20-04, segundo semestre 2026) ----------
        Stage("marco", 3, "Primer estado de avance: problema y marco teórico",
            "Afina el planteamiento y la justificación, y construye el marco teórico de tu investigación.",
            "Primer estado de avance (20 % de la nota de Trabajo de Título III).\n" +
                "Capítulos I y II: planteamiento del problema (objetivos, delimitación, preguntas, justificación y " +
                "viabilidad) y marco teórico (antecedentes investigativos, bases teóricas y marco conceptual; marco legal " +
                "o institucional si corresponde). Citas y referencias en norma APA 7.ª edición.",
            listOf("Actualiza el planteamiento: objetivos, delimitación, preguntas o hipótesis, justificación y viabilidad.",
                "Busca fuentes en bases académicas, repositorios de tesis, normativa y organismos oficiales.",
                "Organiza el marco teórico por variables o categorías, no por autores.",
                "Presenta los antecedentes de lo internacional a lo local y compáralos entre sí.",
                "Elige y justifica la teoría que sustenta tu trabajo.",
                "Cierra con una síntesis o un mapa conceptual de las variables y sus relaciones."),
            listOf("El planteamiento está alineado con los objetivos y las preguntas",
                "Los antecedentes se comparan y sintetizan, no solo se resumen",
                "La teoría elegida se justifica en relación con el problema",
                "Las variables o categorías quedan definidas para operacionalizarlas",
                "Citas y referencias en APA 7, sin plagio (revisión con Turnitin)"),
            LocalDate.of(2026, 8, 28)),
        Stage("metodo", 3, "Segundo estado de avance: marco metodológico",
            "Define el diseño, la población o muestra, las técnicas e instrumentos y los resguardos éticos del trabajo de campo.",
            "Segundo estado de avance (30 % de la nota de Trabajo de Título III).\n" +
                "Capítulo III: diseño, tipo y enfoque de la investigación; universo, población o muestra; técnicas, " +
                "instrumentos y recolección de la información; rigor metodológico, ético y trabajo de campo. " +
                "Instrumentos y consentimientos en anexos.",
            listOf("Justifica el enfoque (cuantitativo, cualitativo o mixto) y el diseño según tu pregunta.",
                "Declara el alcance y verifica que coincida con los verbos de tus objetivos.",
                "Define población, muestra, tipo de muestreo y criterios de inclusión y exclusión.",
                "Operacionaliza las variables o define las categorías a partir del marco teórico.",
                "Valida tus instrumentos con 3 a 5 expertos y una prueba piloto.",
                "Describe el procedimiento de campo, el plan de análisis y los resguardos éticos."),
            listOf("El enfoque, el alcance y el diseño son coherentes con los objetivos",
                "La muestra y el tipo de muestreo están justificados",
                "Las técnicas e instrumentos están validados y vinculados a los objetivos",
                "El procedimiento está descrito de forma que el estudio se pueda replicar",
                "Los resguardos éticos están descritos"),
            LocalDate.of(2026, 10, 2)),
        Stage("final", 3, "Informe final: resultados y conclusiones",
            "Presenta los resultados por objetivo, discútelos con el marco teórico y concluye respondiendo la pregunta.",
            "Informe final (parte del 50 % «Informe final y defensa» de Trabajo de Título III).\n" +
                "Informe completo: capítulos I a III, análisis de resultados por objetivo con discusión, conclusiones por " +
                "objetivo, propuesta de alternativas de solución, limitaciones, recomendaciones, referencias en norma " +
                "APA 7.ª edición y anexos. Revisado con el software antiplagio Turnitin.",
            listOf("Prepara los datos e informa cuántos casos quedaron válidos.",
                "Presenta los resultados por objetivo específico, con tablas y figuras numeradas y comentadas.",
                "Discute cada hallazgo comparándolo con los antecedentes y la teoría.",
                "Redacta una conclusión por objetivo y responde explícitamente la pregunta de investigación.",
                "Propón alternativas de solución, recomendaciones y limitaciones a partir de los resultados.",
                "Verifica con la matriz de consistencia que título, pregunta, objetivos y conclusiones dicen lo mismo.",
                "Revisa citas, referencias, formato y ortografía, y pasa el documento por Turnitin."),
            listOf("Los resultados están ordenados por objetivo y respaldados por datos",
                "La discusión contrasta los hallazgos con el marco teórico",
                "Las conclusiones responden la pregunta y no agregan datos nuevos",
                "La propuesta de solución se deriva de los resultados",
                "El informe cumple el formato, la norma APA 7 y la revisión antiplagio"),
            LocalDate.of(2026, 11, 6)),
        Stage("defensa", 3, "Defensa solemne",
            "Prepara la exposición de tu trabajo ante la comisión en la ceremonia de defensa.",
            "Defensa solemne (parte del 50 % «Informe final y defensa» de Trabajo de Título III). " +
                "Semana del 16 al 20 de noviembre de 2026; repetición del 22 al 26 de noviembre.\n" +
                "Presentación de 20 a 25 minutos con material de apoyo, centrada en el problema, los objetivos, la " +
                "metodología, los resultados clave y las conclusiones.",
            listOf("Prepara el material de apoyo siguiendo la estructura entregada por los docentes.",
                "Centra la exposición en problema, objetivos, metodología, resultados clave y conclusiones.",
                "Ensaya al menos 4 veces para ajustar los tiempos (20 a 25 minutos) y la oratoria.",
                "Prepara respuestas a las preguntas que suele hacer la comisión en cada capítulo.",
                "Ten a mano la matriz de consistencia como apoyo para responder."),
            listOf("La exposición respeta el tiempo y la estructura entregada",
                "Explica con claridad el problema, el método, los resultados y las conclusiones",
                "Responde a la comisión con dominio y fundamentos",
                "El material de apoyo es claro y pertinente"),
            LocalDate.of(2026, 11, 16)),
    )

    /** Calendario de actividades académicas 2026 de ESUCAR (fechas sujetas a cambios de la institución). */
    val calendario = listOf(
        EventoAcademico(LocalDate.of(2026, 3, 4), "Inicio del semestre académico y de las clases"),
        EventoAcademico(LocalDate.of(2026, 4, 24), "Estado de avance de Trabajo de Título"),
        EventoAcademico(LocalDate.of(2026, 5, 29), "Estado de avance de Trabajo de Título"),
        EventoAcademico(LocalDate.of(2026, 6, 19), "Informe final de Trabajo de Título"),
        EventoAcademico(LocalDate.of(2026, 7, 6), "Exámenes semestrales", LocalDate.of(2026, 7, 17)),
        EventoAcademico(LocalDate.of(2026, 7, 6), "Entrega de temas de Trabajo de Título a Jefatura de Estudio", LocalDate.of(2026, 7, 8)),
        EventoAcademico(LocalDate.of(2026, 7, 11), "Resultado de la validación del tema a investigar"),
        EventoAcademico(LocalDate.of(2026, 7, 20), "Exámenes de repetición", LocalDate.of(2026, 7, 23)),
        EventoAcademico(LocalDate.of(2026, 7, 23), "Término del primer semestre académico"),
        EventoAcademico(LocalDate.of(2026, 7, 27), "Inicio de clases del segundo semestre"),
        EventoAcademico(LocalDate.of(2026, 8, 28), "Estado de avance de Trabajo de Título"),
        EventoAcademico(LocalDate.of(2026, 10, 2), "Estado de avance de Trabajo de Título"),
        EventoAcademico(LocalDate.of(2026, 11, 6), "Informe final de Trabajo de Título"),
        EventoAcademico(LocalDate.of(2026, 11, 16), "Defensas solemnes de Trabajo de Título", LocalDate.of(2026, 11, 20)),
        EventoAcademico(LocalDate.of(2026, 11, 22), "Repetición de defensas solemnes", LocalDate.of(2026, 11, 26)),
        EventoAcademico(LocalDate.of(2026, 12, 7), "Exámenes semestrales", LocalDate.of(2026, 12, 11)),
        EventoAcademico(LocalDate.of(2026, 12, 7), "Entrega de temas de Trabajo de Título a Jefatura de Estudio", LocalDate.of(2026, 12, 11)),
        EventoAcademico(LocalDate.of(2026, 12, 14), "Exámenes de repetición", LocalDate.of(2026, 12, 17)),
        EventoAcademico(LocalDate.of(2026, 12, 17), "Término del semestre y cierre académico"),
        EventoAcademico(LocalDate.of(2026, 12, 18), "Resultado de la validación del tema a investigar"),
    )

    /** Preguntas sobre el uso de la propia app (no vienen de la guía metodológica). */
    private val faqsApp = listOf(
        Faq("¿Qué significa que un hito esté «Enviado»?", "Uso de la app",
            "Que registraste la entrega del hito en la app y quedó guardada en el servidor del proyecto para que tu profesor guía la revise. " +
                "El documento se entrega por el canal que indique la asignatura; puedes vincularlo en la etapa. " +
                "El profesor lo aprueba o lo devuelve con retroalimentación, y verás su respuesta en la app."),
        Faq("¿Puedo usar la app sin internet?", "Uso de la app",
            "Sí. La guía, las preguntas frecuentes, las listas de chequeo, las fechas y la última copia de tu bitácora se leen sin conexión. " +
                "Para registrar avances, enviar hitos o ver las revisiones necesitas conexión con los servicios del proyecto. " +
                "Los recordatorios de entrega requieren el permiso de notificaciones."),
        Faq("¿Qué hago si un hito se retrasa?", "Uso de la app",
            "Revisa en la lista de avance qué te falta, registra tus dificultades en la bitácora y acuerda un plan con tu profesor guía. " +
                "La app marca los hitos vencidos; solo el profesor puede cambiar la fecha límite y aprobar o devolver un hito."),
        Faq("¿De dónde salen las fechas de entrega?", "Uso de la app",
            "Del calendario de actividades académicas 2026 de ESUCAR: estados de avance, informes finales y defensas solemnes. " +
                "La institución puede modificar esas fechas; tu profesor guía puede ajustarlas en la app."),
    )

    /** Preguntas de la guía metodológica (por capítulo) más las de uso de la app. */
    val faqs: List<Faq> = faqsGuia + faqsApp
}
