package com.example.legal

data class OfficialPortal(
    val id: String,
    val title: String,
    val category: String,
    val url: String,
    val description: String,
    val verificationTag: String
)

data class JudicialSeat(
    val id: String,
    val name: String,
    val circumscription: String,
    val department: String,
    val address: String,
    val phone: String,
    val hours: String,
    val latitude: Double,
    val longitude: Double
)

data class LegalCodeSeed(
    val chunkId: String,
    val codeName: String,
    val lawNumber: String,
    val article: String,
    val fuero: String,
    val title: String,
    val text: String,
    val officialUrl: String
)

data class CitizenGuideItem(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val steps: List<String>,
    val legalBasis: String,
    val officialUrl: String
)

object ParaguayLegalCatalog {

    val officialPortals: List<OfficialPortal> = listOf(
        OfficialPortal(
            id = "bacn",
            title = "BACN · Leyes Paraguayas",
            category = "Legislación Vigente",
            url = "https://www.bacn.gov.py/leyes-paraguayas",
            description = "Biblioteca y Archivo Central del Congreso de la Nación. Texto oficial actualizado de leyes sancionadas y promulgadas.",
            verificationTag = "Fuente Primaria Congreso"
        ),
        OfficialPortal(
            id = "pj",
            title = "Poder Judicial del Paraguay",
            category = "Institucional",
            url = "https://www.pj.gov.py/",
            description = "Portal institucional del Poder Judicial: comunicados, asuetos, acordadas, tasas judiciales y servicios ciudadanos.",
            verificationTag = "Portal Oficial PJ"
        ),
        OfficialPortal(
            id = "csj_portal",
            title = "CSJ · Portal Principal",
            category = "Corte Suprema",
            url = "https://www.csj.gov.py/portal",
            description = "Portal de la Corte Suprema de Justicia con avisos procesales, circunscripciones y mesa de entrada.",
            verificationTag = "CSJ Oficial"
        ),
        OfficialPortal(
            id = "csj_gestion",
            title = "CSJ · Gestión Jurisdiccional",
            category = "Expediente Electrónico",
            url = "https://www.csj.gov.py/gestion/",
            description = "Guías, instructivos y acceso al sistema de tramitación electrónica de causas y notificaciones electrónicas.",
            verificationTag = "Gestión Judicial"
        ),
        OfficialPortal(
            id = "csj_jurisprudencia",
            title = "CSJ · Jurisprudencia",
            category = "Fallos y Acuerdos",
            url = "https://www.csj.gov.py/jurisprudencia/",
            description = "Buscador de Acuerdos y Sentencias de la Corte Suprema de Justicia y Tribunales de Apelación.",
            verificationTag = "Doctrina Judicial"
        ),
        OfficialPortal(
            id = "csj_legislacion",
            title = "CSJ · Legislación y Acordadas",
            category = "Normativa Judicial",
            url = "https://www.csj.gov.py/legislacion/",
            description = "Compendio de acordadas, resoluciones de superintendencia y códigos procesales vigentes.",
            verificationTag = "Acordadas CSJ"
        ),
        OfficialPortal(
            id = "csj_login",
            title = "Apps CSJ · Acceso Usuario Parte",
            category = "Portal Profesional",
            url = "https://apps.csj.gov.py/login",
            description = "Ingreso autenticado para abogados y partes al portal de notificaciones y presentaciones electrónicas (límite 15 MB).",
            verificationTag = "Acceso Seguro CSJ"
        ),
        OfficialPortal(
            id = "csj_ingresos",
            title = "Apps CSJ · Ingresos Judiciales",
            category = "Tasas y Liquidación",
            url = "https://apps.csj.gov.py/ingresos-judiciales",
            description = "Liquidación y pago de tasas judiciales, antecedentes y aranceles ante la Dirección de Ingresos Judiciales.",
            verificationTag = "Tasas Judiciales"
        )
    )

    val judicialSeats: List<JudicialSeat> = listOf(
        JudicialSeat("cap", "Palacio de Justicia de Asunción", "Capital", "Asunción", "Av. Carlos Antonio López y Mariano Roque Alonso, Sajonia", "021 439 4000 · Infojusticia 0800 11 8772", "Lun–Vie 07:00–13:00", -25.2869, -57.6512),
        JudicialSeat("cen", "Palacio de Justicia de San Lorenzo", "Central", "Central", "Av. Mariscal Estigarribia y Saturio Ríos, San Lorenzo", "021 582 400", "Lun–Vie 07:00–13:00", -25.3418, -57.5089),
        JudicialSeat("ap", "Palacio de Justicia de Ciudad del Este", "Alto Paraná", "Alto Paraná", "Av. Rafael Franco y Calle 11, Área 1, Ciudad del Este", "061 500 840", "Lun–Vie 07:00–13:00", -25.5163, -54.6111),
        JudicialSeat("ita", "Palacio de Justicia de Encarnación", "Itapúa", "Itapúa", "Calle Padre Kreusser e/ Independencia Nacional", "071 203 180", "Lun–Vie 07:00–13:00", -27.3306, -55.8667),
        JudicialSeat("gua", "Palacio de Justicia de Villarrica", "Guairá", "Guairá", "Av. España y Humaitá, Villarrica", "0541 42 420", "Lun–Vie 07:00–13:00", -25.7495, -56.4352),
        JudicialSeat("caa", "Palacio de Justicia de Coronel Oviedo", "Caaguazú", "Caaguazú", "Ruta PY02 Km 132, Coronel Oviedo", "0521 202 315", "Lun–Vie 07:00–13:00", -25.4444, -56.4403),
        JudicialSeat("ama", "Palacio de Justicia de Pedro Juan Caballero", "Amambay", "Amambay", "Av. Dr. Francia y Alberdi, Pedro Juan Caballero", "0336 272 450", "Lun–Vie 07:00–13:00", -22.5472, -55.7333),
        JudicialSeat("con", "Palacio de Justicia de Concepción", "Concepción", "Concepción", "Av. Pinedo y Presidente Franco, Concepción", "0331 242 210", "Lun–Vie 07:00–13:00", -23.4064, -57.4344),
        JudicialSeat("sp", "Sede Judicial de San Pedro del Ycuamandyyú", "San Pedro", "San Pedro", "Calle Mcal. López y Fulgencio Yegros", "0342 222 180", "Lun–Vie 07:00–13:00", -24.0933, -57.0758),
        JudicialSeat("cor", "Palacio de Justicia de Caacupé", "Cordillera", "Cordillera", "Ruta PY02 Km 54, Caacupé", "0511 242 610", "Lun–Vie 07:00–13:00", -25.3858, -57.1408),
        JudicialSeat("par", "Palacio de Justicia de Paraguarí", "Paraguarí", "Paraguarí", "Av. Gral. Caballero y 14 de Mayo, Paraguarí", "0531 432 240", "Lun–Vie 07:00–13:00", -25.6208, -57.1472),
        JudicialSeat("mis", "Sede Judicial de San Juan Bautista", "Misiones", "Misiones", "Calle Monseñor Rojas y 14 de Mayo", "0217 212 310", "Lun–Vie 07:00–13:00", -26.6694, -57.1458),
        JudicialSeat("nee", "Palacio de Justicia de Pilar", "Ñeembucú", "Ñeembucú", "Calle 14 de Mayo y Gral. Díaz, Pilar", "0786 232 190", "Lun–Vie 07:00–13:00", -26.8587, -58.3064),
        JudicialSeat("caaz", "Sede Judicial de Caazapá", "Caazapá", "Caazapá", "Calle 25 de Mayo y Mcal. Estigarribia", "0542 232 210", "Lun–Vie 07:00–13:00", -26.1958, -56.3681),
        JudicialSeat("can", "Palacio de Justicia de Salto del Guairá", "Canindeyú", "Canindeyú", "Av. Paraguay y Ruta PY03, Salto del Guairá", "046 242 510", "Lun–Vie 07:00–13:00", -24.0625, -54.3069),
        JudicialSeat("ph", "Sede Judicial de Villa Hayes", "Presidente Hayes", "Presidente Hayes", "Ruta Transchaco Km 31, Villa Hayes", "0226 262 340", "Lun–Vie 07:00–13:00", -25.0931, -57.5236),
        JudicialSeat("boq", "Sede Judicial de Filadelfia", "Boquerón", "Boquerón", "Av. Hindenburg y Trebol, Filadelfia", "0491 432 280", "Lun–Vie 07:00–13:00", -22.3394, -60.0317),
        JudicialSeat("altpy", "Sede Judicial de Fuerte Olimpo", "Alto Paraguay", "Alto Paraguay", "Zona Centro, Fuerte Olimpo", "0497 280 120", "Lun–Vie 07:00–13:00", -21.0414, -57.8736)
    )

    val legalCorpusSeeds: List<LegalCodeSeed> = listOf(
        LegalCodeSeed(
            chunkId = "cn_art_16_17",
            codeName = "Constitución Nacional (1992)",
            lawNumber = "CN 1992",
            article = "Arts. 16 y 17",
            fuero = "CONSTITUCIONAL",
            title = "Defensa en juicio y derechos procesales",
            text = "La defensa en juicio de las personas y de sus derechos es inviolable. En el proceso penal o en cualquier otro del cual pudiera derivarse pena o sanción, toda persona tiene derecho a que sea presumida su inocencia, a ser juzgada en juicio público, a no ser condenada sin juicio previo fundado en ley anterior, y a la asistencia de un defensor desde el primer momento del procedimiento.",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        LegalCodeSeed(
            chunkId = "cn_art_132_134",
            codeName = "Constitución Nacional (1992)",
            lawNumber = "CN 1992",
            article = "Arts. 132 al 134",
            fuero = "CONSTITUCIONAL",
            title = "Garantías constitucionales: Inconstitucionalidad, Hábeas Corpus y Amparo",
            text = "La Corte Suprema de Justicia tiene facultad para declarar la inconstitucionalidad de las normas jurídicas y de las resoluciones judiciales. Toda persona ilegalmente privada de su libertad puede interponer Hábeas Corpus (preventivo, reparador o genérico). Quien por un acto u omisión manifiestamente ilegítimo se considere lesionado o en peligro inminente en derechos constitucionales sin otra vía ordinaria urgente puede promover Acción de Amparo.",
            officialUrl = "https://www.csj.gov.py/jurisprudencia/"
        ),
        LegalCodeSeed(
            chunkId = "cn_art_135",
            codeName = "Constitución Nacional (1992)",
            lawNumber = "CN 1992",
            article = "Art. 135",
            fuero = "CONSTITUCIONAL",
            title = "Hábeas Data",
            text = "Toda persona podrá acceder a la información y a los datos que sobre sí misma, o sobre sus bienes, obren en registros oficiales o privados de carácter público, así como conocer el uso que se haga de los mismos y su finalidad. Podrá solicitar ante el magistrado competente la actualización, la rectificación o la destrucción de aquellos si fuesen erróneos o afectaran ilegítimamente sus derechos.",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        LegalCodeSeed(
            chunkId = "cc_art_715",
            codeName = "Código Civil Paraguayo",
            lawNumber = "Ley N° 1183/85",
            article = "Art. 715",
            fuero = "CIVIL",
            title = "Fuerza obligatoria de los contratos",
            text = "Las convenciones hechas en los contratos forman para las partes una regla a la cual deben someterse como a la ley misma, y deben ser cumplidas de buena fe. Ellas obligan a lo que esté expresado, y a todas las consecuencias virtualmente comprendidas.",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        LegalCodeSeed(
            chunkId = "cc_art_1833_1835",
            codeName = "Código Civil Paraguayo",
            lawNumber = "Ley N° 1183/85",
            article = "Arts. 1833–1835",
            fuero = "CIVIL",
            title = "Responsabilidad civil por hecho ilícito y reparación del daño",
            text = "El que comete un acto ilícito queda obligado a resarcir el daño. Si no hubiere culpa, se debe igualmente indemnización en los casos previstos por la ley directa o indirectamente. Existirá daño siempre que se causare a otro algún perjuicio en su persona, en sus derechos o facultades, o en las cosas de su dominio o posesión.",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        LegalCodeSeed(
            chunkId = "cpc_art_145_147",
            codeName = "Código Procesal Civil",
            lawNumber = "Ley N° 1337/88",
            article = "Arts. 145–147",
            fuero = "CIVIL",
            title = "Cómputo de plazos procesales e improrrogabilidad",
            text = "Los plazos legales o judiciales son perentorios e improrrogables, salvo disposición en contrario o acuerdo de partes cuando proceda. Los plazos en días se computan por días hábiles, excluyendo sábados, domingos, feriados y asuetos declarados por la Corte Suprema de Justicia. Comienzan a correr desde el día siguiente a la notificación.",
            officialUrl = "https://www.csj.gov.py/legislacion/"
        ),
        LegalCodeSeed(
            chunkId = "cpc_art_224_235",
            codeName = "Código Procesal Civil",
            lawNumber = "Ley N° 1337/88",
            article = "Arts. 224 y 235",
            fuero = "CIVIL",
            title = "Excepciones previas y contestación de la demanda",
            text = "En el juicio ordinario civil, el demandado deberá contestar la demanda dentro del plazo de diez y ocho (18) días hábiles. Las excepciones previas (incompetencia, falta de personería, litispendencia, defecto legal, cosa juzgada, prescripción) se opondrán conjuntamente dentro de los primeros nueve (9) días, corriendo traslado por seis (6) días hábiles.",
            officialUrl = "https://www.csj.gov.py/legislacion/"
        ),
        LegalCodeSeed(
            chunkId = "cpc_art_396_apelacion",
            codeName = "Código Procesal Civil",
            lawNumber = "Ley N° 1337/88",
            article = "Art. 396",
            fuero = "CIVIL",
            title = "Plazo para interponer recurso de apelación",
            text = "El plazo para apelar será de cinco (5) días hábiles para las sentencias definitivas y de tres (3) días hábiles para las otras resoluciones (autos interlocutorios y providencias), salvo disposición especial en contrario.",
            officialUrl = "https://www.csj.gov.py/legislacion/"
        ),
        LegalCodeSeed(
            chunkId = "cp_art_14_15",
            codeName = "Código Penal Paraguayo",
            lawNumber = "Ley N° 1160/97",
            article = "Arts. 14–17",
            fuero = "PENAL",
            title = "Dolo, culpa y clasificación entre crímenes y delitos",
            text = "Solo será punible la conducta dolosa, salvo que la ley sancione expresamente la conducta culposa. Son crímenes los hechos punibles cuya sanción legal sea pena privativa de libertad mayor de cinco años; son delitos aquellos cuya pena privativa de libertad sea de hasta cinco años o multa.",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        LegalCodeSeed(
            chunkId = "cpp_art_242_prision",
            codeName = "Código Procesal Penal",
            lawNumber = "Ley N° 1286/98",
            article = "Art. 242 (Modif. Ley 6350/19)",
            fuero = "PENAL",
            title = "Presupuestos de la prisión preventiva",
            text = "El juez podrá decretar la prisión preventiva después de oído el imputado, únicamente cuando sea indispensable y concurran conjuntamente: 1) elementos de convicción suficientes sobre la existencia de un hecho punible grave; 2) sospecha razonable de participación; 3) peligro de fuga o peligro de obstrucción de un acto concreto de investigación.",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        LegalCodeSeed(
            chunkId = "ct_art_87_91",
            codeName = "Código del Trabajo",
            lawNumber = "Ley N° 213/93",
            article = "Arts. 87 y 91",
            fuero = "LABORAL",
            title = "Preaviso e indemnización por despido injustificado",
            text = "Cumplido el período de prueba, ninguna parte podrá terminar el contrato por tiempo indefinido sin preaviso: 30 días (hasta 1 año), 45 días (más de 1 hasta 5 años), 60 días (más de 5 hasta 10 años), y 90 días (más de 10 años). En caso de despido sin causa justificada, el empleador abonará indemnización equivalente a quince (15) salarios diarios por cada año de servicio o fracción superior a seis meses.",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        LegalCodeSeed(
            chunkId = "ct_art_399",
            codeName = "Código del Trabajo",
            lawNumber = "Ley N° 213/93",
            article = "Art. 399–401",
            fuero = "LABORAL",
            title = "Prescripción de acciones laborales",
            text = "Las acciones acordadas por el Código del Trabajo o derivadas del contrato individual o colectivo de trabajo prescribirán al año de haber nacido ellas, salvo plazos especiales de sesenta (60) días para reclamar por despido injustificado o nulidad, contados desde el día siguiente al hecho.",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        LegalCodeSeed(
            chunkId = "cna_art_3_97",
            codeName = "Código de la Niñez y la Adolescencia",
            lawNumber = "Ley N° 1680/01",
            article = "Arts. 3 y 97",
            fuero = "NINEZ",
            title = "Interés superior del niño y asistencia alimenticia",
            text = "Toda medida que se adopte respecto al niño o adolescente estará fundada en su interés superior. El niño y el adolescente tienen derecho a recibir asistencia alimenticia que comprenda sustento, habitación, vestido, salud y educación, fijada judicialmente en proporción a las necesidades del beneficiario y posibilidades del obligado.",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        LegalCodeSeed(
            chunkId = "hon_ley_1376",
            codeName = "Arancel de Honorarios de Abogados y Procuradores",
            lawNumber = "Ley N° 1376/88",
            article = "Arts. 21, 32 y 33",
            fuero = "CIVIL",
            title = "Regulación judicial de honorarios profesionales",
            text = "En los juicios susceptibles de apreciación pecuniaria, los honorarios del abogado de la parte vencedora se regularán entre el cinco por ciento (5%) y el veinte por ciento (20%) del monto del juicio, considerando la complejidad, el mérito de la labor y la cuantía económica. En causas sin valor pecuniario se aplica escala en jornales mínimos.",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        LegalCodeSeed(
            chunkId = "csj_acordada_1107",
            codeName = "Acordada CSJ · Expediente Electrónico",
            lawNumber = "Acordada N° 1107/16 y concordantes",
            article = "Reglamento Portal Gestión",
            fuero = "ADMINISTRATIVO",
            title = "Presentaciones y notificaciones electrónicas ante la CSJ",
            text = "Los escritos electrónicos presentados mediante el Portal de Gestión Jurisdiccional (apps.csj.gov.py/login) deberán adjuntarse en formato PDF legible respetando el límite máximo de 15 MB por envío. Las notificaciones electrónicas quedan perfeccionadas conforme al calendario procesal del juzgado.",
            officialUrl = "https://www.csj.gov.py/gestion/"
        ),
        LegalCodeSeed(
            chunkId = "ley_6534_datos",
            codeName = "Protección de Datos Personales Crediticios",
            lawNumber = "Ley N° 6534/20",
            article = "Arts. 4, 9 y 15",
            fuero = "ADMINISTRATIVO",
            title = "Consentimiento informado y derecho de supresión (Informconf / burós)",
            text = "El tratamiento de datos personales crediticios requiere consentimiento expreso e informado. Las deudas canceladas o prescriptas deben eliminarse de los registros negativos en plazo perentorio, pudiendo ejercerse Hábeas Data ante incumplimiento.",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        )
    )

    val citizenGuides: List<CitizenGuideItem> = listOf(
        CitizenGuideItem(
            id = "guia_usuario_parte",
            title = "Cómo consultar tu expediente en el Portal de la CSJ (Usuario Parte)",
            category = "Poder Judicial",
            summary = "Pasos oficiales para que cualquier ciudadano consulte su causa judicial o solicite acceso de Usuario Parte ante la Corte Suprema de Justicia.",
            steps = listOf(
                "1. Ingresá a www.pj.gov.py o www.csj.gov.py/gestion/ para verificar la circunscripción de tu juzgado.",
                "2. Si sos parte en un juicio (actor o demandado), acudí con tu Cédula de Identidad Civil vigente a la Mesa de Entrada o Secretaría del Juzgado interviniente para solicitar tu clave de Usuario Parte.",
                "3. También podés comunicarte a Infojusticia (0800 11 8772, línea gratuita) para orientación sobre ubicación de juzgados.",
                "4. Una vez habilitado, iniciá sesión en apps.csj.gov.py/login para ver actuaciones y resoluciones."
            ),
            legalBasis = "Acordada CSJ N° 1107/16 · Ley Orgánica Judicial",
            officialUrl = "https://www.csj.gov.py/gestion/"
        ),
        CitizenGuideItem(
            id = "guia_despido_laboral",
            title = "Qué hacer ante un despido injustificado en Paraguay",
            category = "Derecho Laboral",
            summary = "Plazos y derechos inmediatos del trabajador bajo el Código del Trabajo (Ley N° 213/93).",
            steps = listOf(
                "1. Solicitá por escrito la comunicación de despido o conservá mensajes/telegramas colacionados.",
                "2. Tenés un plazo breve de 60 días para reclamar nulidad o indemnización ante el Juzgado Laboral o mediación del MTESS.",
                "3. Calculá tu liquidación en la pestaña Despacho -> Calculadoras PY (Preaviso Art. 87, Indemnización Art. 91, Aguinaldo y Vacaciones).",
                "4. En caso de insolvencia económica, podés acudir al Ministerio de la Defensa Pública gratuitamente."
            ),
            legalBasis = "Arts. 87, 91, 218, 243 y 399 del Código del Trabajo (Ley 213/93)",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        ),
        CitizenGuideItem(
            id = "guia_amparo_habeas_data",
            title = "Cómo eliminar datos crediticios erróneos o prescriptos (Hábeas Data)",
            category = "Garantías Constitucionales",
            summary = "Protección de tu historial crediticio conforme al Art. 135 CN y Ley N° 6534/20.",
            steps = listOf(
                "1. Reuní tu comprobante de pago, finiquito o constancia de prescripción de la deuda.",
                "2. Presentá reclamo formal ante la empresa acreedora y el buró de información crediticia exigiendo rectificación en 5 días hábiles.",
                "3. Ante silencio o negativa, podés promover una garantía constitucional de Hábeas Data con patrocinio de abogado."
            ),
            legalBasis = "Art. 135 Constitución Nacional · Ley N° 6534/20",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas"
        )
    )
}
