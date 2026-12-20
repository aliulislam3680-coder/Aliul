package com.example.data

data class NcertChapter(
    val id: String,
    val subject: String,
    val classLevel: String,
    val unit: String,
    val chapterNumber: Int,
    val title: String,
    val topics: List<String>,
    val weightage: String
)

object NcertCatalog {
    val subjects = listOf("Physics", "Chemistry", "Biology")
    val difficulties = listOf("NEET", "JEE Main", "JEE Advanced", "Olympiad")
    val questionFormats = listOf(
        "MCQ",
        "Assertion-Reason",
        "Match the Following",
        "Numerical"
    )

    val chapters: List<NcertChapter> = listOf(
        // PHYSICS CLASS 11
        NcertChapter("phy_11_01", "Physics", "11", "Mechanics", 1, "Units and Measurements",
            listOf("SI Units", "Dimensional Analysis", "Significant Figures", "Error Propagation"), "Medium"),
        NcertChapter("phy_11_02", "Physics", "11", "Mechanics", 2, "Motion in a Straight Line",
            listOf("Kinematics Equations", "v-t & x-t Graphs", "Relative Velocity", "Free Fall"), "Medium"),
        NcertChapter("phy_11_03", "Physics", "11", "Mechanics", 3, "Motion in a Plane",
            listOf("Vector Addition", "Projectile Motion", "Uniform Circular Motion", "River-Boat Problems"), "High"),
        NcertChapter("phy_11_04", "Physics", "11", "Mechanics", 4, "Laws of Motion",
            listOf("Newton's Laws", "Friction", "Circular Banking", "Free Body Diagrams"), "High"),
        NcertChapter("phy_11_05", "Physics", "11", "Mechanics", 5, "Work, Energy and Power",
            listOf("Work-Energy Theorem", "Potential Energy", "Collisions", "Vertical Circle"), "High"),
        NcertChapter("phy_11_06", "Physics", "11", "Mechanics", 6, "System of Particles and Rotational Motion",
            listOf("Center of Mass", "Torque & Angular Momentum", "Moment of Inertia", "Rolling Motion"), "High"),
        NcertChapter("phy_11_07", "Physics", "11", "Mechanics", 7, "Gravitation",
            listOf("Kepler's Laws", "Gravitational Potential", "Escape Velocity", "Orbital Satellites"), "Medium"),
        NcertChapter("phy_11_08", "Physics", "11", "Bulk Matter", 8, "Mechanical Properties of Solids & Fluids",
            listOf("Stress-Strain Curve", "Bernoulli's Principle", "Viscosity & Stokes Law", "Surface Tension"), "Medium"),
        NcertChapter("phy_11_09", "Physics", "11", "Thermodynamics", 9, "Thermodynamics & Kinetic Theory",
            listOf("First Law", "Carnot Engine", "Isothermal & Adiabatic", "RMS Speed"), "High"),
        NcertChapter("phy_11_10", "Physics", "11", "Oscillations & Waves", 10, "Oscillations and Waves",
            listOf("SHM Equations", "Simple Pendulum", "Standing Waves", "Beats & Organ Pipes"), "High"),
        // PHYSICS CLASS 12
        NcertChapter("phy_12_01", "Physics", "12", "Electrostatics", 1, "Electric Charges and Fields",
            listOf("Coulomb's Law", "Electric Dipole", "Electric Flux", "Gauss's Law"), "High"),
        NcertChapter("phy_12_02", "Physics", "12", "Electrostatics", 2, "Electrostatic Potential and Capacitance",
            listOf("Equipotential Surfaces", "Parallel Plate Capacitor", "Dielectrics", "Energy Stored"), "High"),
        NcertChapter("phy_12_03", "Physics", "12", "Current Electricity", 3, "Current Electricity",
            listOf("Drift Velocity", "Kirchhoff's Laws", "Wheatstone Bridge", "Meter Bridge"), "High"),
        NcertChapter("phy_12_04", "Physics", "12", "Magnetism", 4, "Moving Charges and Magnetism",
            listOf("Biot-Savart Law", "Ampere's Law", "Lorentz Force", "Moving Coil Galvanometer"), "High"),
        NcertChapter("phy_12_05", "Physics", "12", "EMI & AC", 5, "Electromagnetic Induction and AC",
            listOf("Faraday's Law", "Lenz's Law", "LCR Resonance", "Transformer"), "High"),
        NcertChapter("phy_12_06", "Physics", "12", "Optics", 6, "Ray Optics and Wave Optics",
            listOf("Lens Maker Formula", "Prism Deviation", "YDSE Interference", "Diffraction & Polarization"), "High"),
        NcertChapter("phy_12_07", "Physics", "12", "Modern Physics", 7, "Dual Nature, Atoms and Nuclei",
            listOf("Photoelectric Effect", "de Broglie Wavelength", "Bohr Model", "Binding Energy"), "High"),
        NcertChapter("phy_12_08", "Physics", "12", "Electronics", 8, "Semiconductor Electronics",
            listOf("p-n Junction", "Zener Diode", "Logic Gates", "Rectifiers"), "High"),

        // CHEMISTRY CLASS 11
        NcertChapter("che_11_01", "Chemistry", "11", "Physical", 1, "Some Basic Concepts of Chemistry",
            listOf("Mole Concept", "Limiting Reagent", "Stoichiometry", "Empirical Formula"), "High"),
        NcertChapter("che_11_02", "Chemistry", "11", "Physical", 2, "Structure of Atom",
            listOf("Bohr Radius & Energy", "Quantum Numbers", "Aufbau & Hund Rule", "Heisenberg Principle"), "High"),
        NcertChapter("che_11_03", "Chemistry", "11", "Inorganic", 3, "Chemical Bonding and Molecular Structure",
            listOf("VSEPR Theory", "Hybridization", "MOT Bond Order", "Hydrogen Bonding"), "High"),
        NcertChapter("che_11_04", "Chemistry", "11", "Physical", 4, "Chemical Thermodynamics",
            listOf("Enthalpy & Hess Law", "Entropy", "Gibbs Free Energy", "Spontaneity"), "High"),
        NcertChapter("che_11_05", "Chemistry", "11", "Physical", 5, "Equilibrium",
            listOf("Le Chatelier Principle", "Kp & Kc", "pH & Buffer Solutions", "Solubility Product Ksp"), "High"),
        NcertChapter("che_11_06", "Chemistry", "11", "Organic", 6, "Organic Chemistry: GOC & Hydrocarbons",
            listOf("IUPAC Naming", "Inductive & Resonance", "Carbocation Stability", "Electrophilic Addition"), "High"),
        // CHEMISTRY CLASS 12
        NcertChapter("che_12_01", "Chemistry", "12", "Physical", 1, "Solutions",
            listOf("Raoult's Law", "Colligative Properties", "van 't Hoff Factor", "Azeotropes"), "High"),
        NcertChapter("che_12_02", "Chemistry", "12", "Physical", 2, "Electrochemistry",
            listOf("Nernst Equation", "Kohlrausch Law", "Faraday's Laws", "Conductance"), "High"),
        NcertChapter("che_12_03", "Chemistry", "12", "Physical", 3, "Chemical Kinetics",
            listOf("Order & Molecularity", "First Order Half-Life", "Arrhenius Equation", "Activation Energy"), "High"),
        NcertChapter("che_12_04", "Chemistry", "12", "Inorganic", 4, "d- and f-Block Elements",
            listOf("Oxidation States", "Colored Ions & Magnetism", "Lanthanoid Contraction", "KMnO4 & K2Cr2O7"), "High"),
        NcertChapter("che_12_05", "Chemistry", "12", "Inorganic", 5, "Coordination Compounds",
            listOf("IUPAC Naming", "VBT & CFT", "Isomerism", "Spectrochemical Series"), "High"),
        NcertChapter("che_12_06", "Chemistry", "12", "Organic", 6, "Aldehydes, Ketones and Carboxylic Acids",
            listOf("Aldol Condensation", "Cannizzaro Reaction", "Nucleophilic Addition", "Acid Strength"), "High"),
        NcertChapter("che_12_07", "Chemistry", "12", "Organic", 7, "Amines and Biomolecules",
            listOf("Basicity of Amines", "Diazonium Salts", "Carbohydrates", "Proteins & Nucleic Acids"), "High"),

        // BIOLOGY CLASS 11
        NcertChapter("bio_11_01", "Biology", "11", "Diversity", 1, "Biological Classification & Plant Kingdom",
            listOf("Five Kingdom System", "Bryophytes vs Pteridophytes", "Gymnosperms", "Life Cycles"), "High"),
        NcertChapter("bio_11_02", "Biology", "11", "Diversity", 2, "Animal Kingdom",
            listOf("Coelom & Symmetry", "Chordata Classes", "Arthropoda & Mollusca", "Unique Features"), "High"),
        NcertChapter("bio_11_03", "Biology", "11", "Cell Biology", 3, "Cell: The Unit of Life",
            listOf("Prokaryotic vs Eukaryotic", "Mitochondria & Plastids", "Endomembrane System", "Ribosomes"), "High"),
        NcertChapter("bio_11_04", "Biology", "11", "Cell Biology", 4, "Cell Cycle and Cell Division",
            listOf("Interphase G1/S/G2", "Mitosis Phases", "Meiosis I Prophase", "Significance of Meiosis"), "High"),
        NcertChapter("bio_11_05", "Biology", "11", "Plant Physiology", 5, "Photosynthesis in Higher Plants",
            listOf("Light Reaction & Z-Scheme", "Calvin Cycle (C3)", "C4 Pathway", "Photorespiration"), "High"),
        NcertChapter("bio_11_06", "Biology", "11", "Plant Physiology", 6, "Respiration in Plants",
            listOf("Glycolysis", "Krebs Cycle", "Electron Transport Chain", "RQ Values"), "High"),
        NcertChapter("bio_11_07", "Biology", "11", "Human Physiology", 7, "Breathing and Exchange of Gases",
            listOf("Respiratory Volumes", "O2 Dissociation Curve", "CO2 Transport", "Neural Regulation"), "High"),
        NcertChapter("bio_11_08", "Biology", "11", "Human Physiology", 8, "Body Fluids and Circulation",
            listOf("Cardiac Cycle", "ECG Waves", "Double Circulation", "Blood Groups"), "High"),
        NcertChapter("bio_11_09", "Biology", "11", "Human Physiology", 9, "Excretory Products & Neural Control",
            listOf("Nephron Counter-Current", "RAAS Mechanism", "Action Potential", "Brain Regions"), "High"),
        NcertChapter("bio_11_10", "Biology", "11", "Human Physiology", 10, "Chemical Coordination and Integration",
            listOf("Pituitary Hormones", "Thyroid & Adrenal", "Insulin vs Glucagon", "Mechanism of Action"), "High"),
        // BIOLOGY CLASS 12
        NcertChapter("bio_12_01", "Biology", "12", "Reproduction", 1, "Sexual Reproduction in Flowering Plants",
            listOf("Microsporogenesis", "Double Fertilization", "Endosperm Development", "Apomixis"), "High"),
        NcertChapter("bio_12_02", "Biology", "12", "Reproduction", 2, "Human Reproduction",
            listOf("Gametogenesis", "Menstrual Cycle", "Fertilization & Implantation", "Placental Hormones"), "High"),
        NcertChapter("bio_12_03", "Biology", "12", "Genetics", 3, "Principles of Inheritance and Variation",
            listOf("Mendel's Laws", "Incomplete Dominance", "Linkage & Recombination", "Pedigree Analysis"), "High"),
        NcertChapter("bio_12_04", "Biology", "12", "Genetics", 4, "Molecular Basis of Inheritance",
            listOf("DNA Replication", "Transcription & Splicing", "Genetic Code", "Lac Operon"), "High"),
        NcertChapter("bio_12_05", "Biology", "12", "Biotechnology", 5, "Biotechnology: Principles and Applications",
            listOf("Restriction Enzymes", "PCR Steps", "pBR322 Vector", "Bt Cotton & Gene Therapy"), "High"),
        NcertChapter("bio_12_06", "Biology", "12", "Health & Ecology", 6, "Human Health and Disease",
            listOf("Innate vs Acquired Immunity", "Antibody Structure", "AIDS & Cancer", "Malaria Life Cycle"), "High"),
        NcertChapter("bio_12_07", "Biology", "12", "Health & Ecology", 7, "Ecology: Populations & Biodiversity",
            listOf("Population Growth Curves", "Energy Flow & Pyramids", "In-situ vs Ex-situ", "Species-Area Curve"), "High")
    )

    fun chaptersFor(subject: String): List<NcertChapter> =
        if (subject == "All" || subject == "Mixed") chapters
        else chapters.filter { it.subject.equals(subject, ignoreCase = true) }

    fun topicsFor(subject: String, chapterTitle: String): List<String> =
        chapters.firstOrNull {
            it.subject.equals(subject, ignoreCase = true) && it.title == chapterTitle
        }?.topics ?: listOf("Core Concepts", "Key Formulas & Diagrams", "High-Yield Applications")
}
