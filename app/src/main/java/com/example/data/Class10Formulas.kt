package com.example.data

import com.example.model.FormulaSubject
import com.example.model.StudyFormula

object Class10Formulas {

    val all: List<StudyFormula> = listOf(
        // ==================== MATHEMATICS ====================
        StudyFormula(
            id = "math_euclid_division",
            subject = FormulaSubject.MATH,
            chapter = "Real Numbers",
            title = "Euclid's Division Lemma & HCF-LCM",
            expression = "a = bq + r  (0 ≤ r < b)\nHCF(a, b) × LCM(a, b) = a × b",
            notes = "For any two positive integers a and b."
        ),
        StudyFormula(
            id = "math_quadratic_roots",
            subject = FormulaSubject.MATH,
            chapter = "Polynomials",
            title = "Zeroes of a Quadratic Polynomial",
            expression = "p(x) = ax² + bx + c\nα + β = -b / a\nα · β = c / a",
            notes = "α and β are zeroes of p(x), where a ≠ 0."
        ),
        StudyFormula(
            id = "math_cubic_roots",
            subject = FormulaSubject.MATH,
            chapter = "Polynomials",
            title = "Zeroes of a Cubic Polynomial",
            expression = "p(x) = ax³ + bx² + cx + d\nα + β + γ = -b / a\nαβ + βγ + γα = c / a\nαβγ = -d / a",
            notes = "Sum, pairwise product sum, and product of zeroes."
        ),
        StudyFormula(
            id = "math_linear_pairs",
            subject = FormulaSubject.MATH,
            chapter = "Linear Equations",
            title = "Consistency of Pair of Linear Equations",
            expression = "a₁/a₂ ≠ b₁/b₂  →  Intersecting (Unique)\na₁/a₂ = b₁/b₂ = c₁/c₂  →  Coincident (Infinite)\na₁/a₂ = b₁/b₂ ≠ c₁/c₂  →  Parallel (No solution)",
            notes = "For a₁x + b₁y + c₁ = 0 and a₂x + b₂y + c₂ = 0."
        ),
        StudyFormula(
            id = "math_quadratic_formula",
            subject = FormulaSubject.MATH,
            chapter = "Quadratic Equations",
            title = "Quadratic Formula & Discriminant",
            expression = "x = (-b ± √(b² - 4ac)) / 2a\nD = b² - 4ac",
            notes = "D > 0: 2 distinct real roots; D = 0: 2 equal real roots; D < 0: no real roots."
        ),
        StudyFormula(
            id = "math_ap_nth_sum",
            subject = FormulaSubject.MATH,
            chapter = "Arithmetic Progressions",
            title = "nth Term & Sum of n Terms of an AP",
            expression = "aₙ = a + (n - 1)d\nSₙ = (n / 2)[2a + (n - 1)d]\nSₙ = (n / 2)(a + l)",
            notes = "a = first term, d = common difference, l = last term."
        ),
        StudyFormula(
            id = "math_coord_distance_section",
            subject = FormulaSubject.MATH,
            chapter = "Coordinate Geometry",
            title = "Distance, Section & Midpoint Formulas",
            expression = "d = √((x₂ - x₁)² + (y₂ - y₁)²)\nP(x, y) = ((m₁x₂ + m₂x₁)/(m₁ + m₂), (m₁y₂ + m₂y₁)/(m₁ + m₂))\nMidpoint = ((x₁ + x₂)/2, (y₁ + y₂)/2)",
            notes = "Section formula divides segment AB internally in ratio m₁ : m₂."
        ),
        StudyFormula(
            id = "math_trig_identities",
            subject = FormulaSubject.MATH,
            chapter = "Trigonometry",
            title = "Trigonometric Identities & Ratios",
            expression = "sin²θ + cos²θ = 1\n1 + tan²θ = sec²θ\n1 + cot²θ = cosec²θ\ntan θ = sin θ / cos θ",
            notes = "Fundamental Class 10 trigonometric identities (0° ≤ θ ≤ 90°)."
        ),
        StudyFormula(
            id = "math_trig_values",
            subject = FormulaSubject.MATH,
            chapter = "Trigonometry",
            title = "Standard Angles (0°, 30°, 45°, 60°, 90°)",
            expression = "sin:  0,  1/2,  1/√2,  √3/2,  1\ncos:  1,  √3/2, 1/√2,  1/2,   0\ntan:  0,  1/√3, 1,     √3,    ∞",
            notes = "Essential angle values for Heights & Distances."
        ),
        StudyFormula(
            id = "math_circle_sector",
            subject = FormulaSubject.MATH,
            chapter = "Areas Related to Circles",
            title = "Sector, Arc Length & Segment Area",
            expression = "Arc Length = (θ / 360°) × 2πr\nArea of Sector = (θ / 360°) × πr²\nArea of Segment = Area(Sector) - Area(Δ)",
            notes = "θ is the central angle in degrees; r is radius."
        ),
        StudyFormula(
            id = "math_mensuration_3d",
            subject = FormulaSubject.MATH,
            chapter = "Surface Areas & Volumes",
            title = "Cylinder, Cone, Sphere & Hemisphere",
            expression = "Cylinder: CSA = 2πrh, TSA = 2πr(r + h), V = πr²h\nCone: CSA = πrl, TSA = πr(r + l), V = (1/3)πr²h, l = √(r² + h²)\nSphere: SA = 4πr², V = (4/3)πr³\nHemisphere: CSA = 2πr², TSA = 3πr², V = (2/3)πr³",
            notes = "r = radius, h = height, l = slant height."
        ),
        StudyFormula(
            id = "math_statistics",
            subject = FormulaSubject.MATH,
            chapter = "Statistics & Probability",
            title = "Mean, Median, Mode & Probability",
            expression = "Mean (x̄) = Σfᵢxᵢ / Σfᵢ\nMedian = l + [(n/2 - cf) / f] × h\nMode = l + [(f₁ - f₀) / (2f₁ - f₀ - f₂)] × h\n3 Median = Mode + 2 Mean\nP(E) + P(not E) = 1",
            notes = "Empirical relation & grouped data formulas."
        ),

        // ==================== PHYSICS ====================
        StudyFormula(
            id = "phy_mirror_lens",
            subject = FormulaSubject.PHYSICS,
            chapter = "Light — Reflection & Refraction",
            title = "Mirror & Lens Formulas + Magnification",
            expression = "Mirror:  1/f = 1/v + 1/u,   m = h'/h = -v/u\nLens:    1/f = 1/v - 1/u,   m = h'/h = v/u\nf = R / 2",
            notes = "Apply New Cartesian sign convention; u is usually negative."
        ),
        StudyFormula(
            id = "phy_refraction_power",
            subject = FormulaSubject.PHYSICS,
            chapter = "Light — Reflection & Refraction",
            title = "Snell's Law, Refractive Index & Lens Power",
            expression = "n₂₁ = sin i / sin r = v₁ / v₂\nn = c / v   (c = 3 × 10⁸ m/s)\nPower P = 1 / f(in metres)  [Unit: Dioptre, D]",
            notes = "Convex lens has +P; concave lens has -P."
        ),
        StudyFormula(
            id = "phy_ohm_charge",
            subject = FormulaSubject.PHYSICS,
            chapter = "Electricity",
            title = "Charge, Current, Potential & Ohm's Law",
            expression = "Q = n · e   (e = 1.6 × 10⁻¹⁹ C)\nI = Q / t   [Ampere]\nV = W / Q   [Volt]\nV = I · R   [Ohm's Law]",
            notes = "1 A = 1 C/s; 1 V = 1 J/C."
        ),
        StudyFormula(
            id = "phy_resistance",
            subject = FormulaSubject.PHYSICS,
            chapter = "Electricity",
            title = "Resistivity, Series & Parallel Circuits",
            expression = "R = ρ · (l / A)\nSeries:    Rₛ = R₁ + R₂ + R₃\nParallel:  1/Rₚ = 1/R₁ + 1/R₂ + 1/R₃",
            notes = "ρ = resistivity (Ω·m), l = length, A = cross-section area."
        ),
        StudyFormula(
            id = "phy_heating_power",
            subject = FormulaSubject.PHYSICS,
            chapter = "Electricity",
            title = "Joule's Law of Heating & Electric Power",
            expression = "H = I²Rt = VIt = (V² / R)t\nP = VI = I²R = V² / R\n1 kWh = 3.6 × 10⁶ J",
            notes = "1 kWh is 1 commercial unit of electrical energy."
        ),

        // ==================== CHEMISTRY ====================
        StudyFormula(
            id = "chem_reactions",
            subject = FormulaSubject.CHEMISTRY,
            chapter = "Chemical Reactions & Equations",
            title = "Key Balanced Class 10 Reactions",
            expression = "2Mg + O₂ → 2MgO\nCaO + H₂O → Ca(OH)₂ + Heat\nCa(OH)₂ + CO₂ → CaCO₃↓ + H₂O\n2FeSO₄ —Δ→ Fe₂O₃ + SO₂ + SO₃",
            notes = "Combination, slaked lime test for CO₂, and thermal decomposition."
        ),
        StudyFormula(
            id = "chem_acids_bases",
            subject = FormulaSubject.CHEMISTRY,
            chapter = "Acids, Bases & Salts",
            title = "Important Salts & Neutralization",
            expression = "Acid + Base → Salt + H₂O\nBleaching Powder: Ca(OH)₂ + Cl₂ → CaOCl₂ + H₂O\nBaking Soda: NaHCO₃  |  Washing Soda: Na₂CO₃·10H₂O\nPlaster of Paris: CaSO₄·½H₂O + 1½H₂O → CaSO₄·2H₂O (Gypsum)",
            notes = "pH < 7 acidic, pH = 7 neutral, pH > 7 basic."
        ),
        StudyFormula(
            id = "chem_metals_thermite",
            subject = FormulaSubject.CHEMISTRY,
            chapter = "Metals & Non-Metals",
            title = "Reactivity Series & Thermite Reaction",
            expression = "K > Na > Ca > Mg > Al > Zn > Fe > Pb > [H] > Cu > Hg > Ag > Au\nThermite: Fe₂O₃(s) + 2Al(s) → 2Fe(l) + Al₂O₃(s) + Heat\nRoasting: 2ZnS + 3O₂ → 2ZnO + 2SO₂",
            notes = "More reactive metal displaces less reactive metal from salt solution."
        ),
        StudyFormula(
            id = "chem_carbon_hydrocarbons",
            subject = FormulaSubject.CHEMISTRY,
            chapter = "Carbon & Its Compounds",
            title = "Homologous Series & Functional Reactions",
            expression = "Alkanes:  CₙH₂ₙ₊₂  (Single bond)\nAlkenes:  CₙH₂ₙ    (Double bond)\nAlkynes:  CₙH₂ₙ₋₂  (Triple bond)\nEsterification: CH₃COOH + C₂H₅OH ⇌ CH₃COOC₂H₅ + H₂O",
            notes = "Successive members differ by -CH₂- unit (14 u molecular mass)."
        ),

        // ==================== BIOLOGY ====================
        StudyFormula(
            id = "bio_photosynthesis",
            subject = FormulaSubject.BIOLOGY,
            chapter = "Life Processes",
            title = "Photosynthesis Balanced Equation",
            expression = "6CO₂ + 12H₂O  —(Sunlight / Chlorophyll)→  C₆H₁₂O₆ + 6O₂ + 6H₂O",
            notes = "Light energy converts to chemical energy; O₂ comes from water."
        ),
        StudyFormula(
            id = "bio_respiration",
            subject = FormulaSubject.BIOLOGY,
            chapter = "Life Processes",
            title = "Aerobic & Anaerobic Respiration",
            expression = "Glucose (6C) → Pyruvate (3C) + Energy  [Cytoplasm]\nAerobic (Mitochondria): Pyruvate → 6CO₂ + 6H₂O + 38 ATP\nYeast (Anaerobic): Pyruvate → Ethanol + CO₂ + 2 ATP\nMuscle (Lack of O₂): Pyruvate → Lactic acid + 2 ATP",
            notes = "Glucose breakdown pathways across organisms."
        ),
        StudyFormula(
            id = "bio_genetics_ratios",
            subject = FormulaSubject.BIOLOGY,
            chapter = "Heredity",
            title = "Mendel's F₂ Monohybrid & Dihybrid Ratios",
            expression = "Monohybrid Phenotypic Ratio = 3 : 1\nMonohybrid Genotypic Ratio  = 1 : 2 : 1 (TT : Tt : tt)\nDihybrid Phenotypic Ratio   = 9 : 3 : 3 : 1",
            notes = "Law of Dominance, Segregation, and Independent Assortment."
        ),
        StudyFormula(
            id = "bio_energy_10percent",
            subject = FormulaSubject.BIOLOGY,
            chapter = "Our Environment",
            title = "Lindeman's 10% Energy Transfer Law",
            expression = "Eₙ₊₁ = 0.10 × Eₙ   (Only 10% moves to next trophic level)",
            notes = "90% of energy is lost as heat and used in life processes at each level."
        )
    )
}
