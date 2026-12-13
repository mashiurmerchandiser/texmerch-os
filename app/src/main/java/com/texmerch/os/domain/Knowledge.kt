package com.texmerch.os.domain

data class Entry(val title: String, val tag: String, val body: String)
data class Library(val key: String, val title: String, val entries: List<Entry>)

private fun parse(text: String) = text.trim().lines().map { line ->
    val (title, tag, body) = line.trim().split('|', limit = 3)
    Entry(title, tag, body)
}

object Knowledge {
    val fabrics = parse("""
Single Jersey|Weft knit|One needle set. Face shows wales, back shows courses. Typical 120-220 GSM. T-shirts and innerwear. Watch curling edges and spirality; balance yarn twist and relax before cutting.
Rib (1x1, 2x2)|Weft knit|Two needle sets in rib gating. High width stretch and recovery, no curling. Typical 180-320 GSM. Collars, cuffs, fitted tops. Often with elastane for recovery.
Interlock|Weft knit|Two interlocked 1x1 ribs. Same smooth face both sides, stable and heavier. Typical 180-300 GSM. Babywear and premium tees.
Pique|Weft knit|Knit and tuck combination giving a textured, breathable surface. Typical 180-260 GSM. Polo shirts. Mercerising improves lustre.
Fleece (3-thread)|Weft knit|Face, tie and fleecy yarns; loop side brushed. Typical 240-400 GSM. Sweatshirts and hoodies. Control pilling and shedding with anti-pilling finish.
French Terry|Weft knit|Like fleece but loops left unbrushed. Typical 180-320 GSM. Loungewear and light sweatshirts.
Woven|Interlaced warp and weft|Basic weaves: plain (poplin, canvas), twill (denim, chino, drill) and satin (sateen). Low stretch unless elastane is used. Specify EPI x PPI, counts and width.
""")

    val dyeing = parse("""
Pretreatment|Preparation|Singeing, desizing (woven), scouring and bleaching remove hairiness, size, waxes and natural colour so dye takes evenly.
Reactive dyeing|Cotton and cellulosics|Dye bonds covalently with fibre. Salt drives exhaustion, alkali fixes. Soaping off unfixed dye is essential for wet rubbing and washing fastness.
Disperse dyeing|Polyester|Applied about 130 °C under pressure, followed by reduction clearing. Watch sublimation on later heat processes.
Acid dyeing|Nylon, wool, silk|Acidic bath. Levelling agents control barriness on nylon.
Vat and indigo|Cotton|Reduced to soluble form, then oxidised on fibre. Indigo sits on the yarn surface, giving denim its wash-down.
Sulphur dyeing|Cotton|Economical deep black, navy and khaki. Needs good oxidation and washing to limit odour and tendering.
Compacting|Finishing|Mechanically pre-shrinks knit fabric to control length shrinkage.
Stentering|Finishing|Sets width, GSM and skew with heat; applies softener and other finishes. Heat-sets elastane blends.
Peaching and brushing|Finishing|Abrasion raises short fibres for a soft hand. Check strength and pilling after.
Enzyme bio-polishing|Finishing|Cellulase removes protruding fibres to reduce pilling and brighten shade. Expect some weight loss.
""")

    val printing = parse("""
Pigment print|Print|Colour held by binder on the surface. Economical and versatile; test rubbing fastness and hand feel.
Reactive print|Print|Dye fixes in cotton by steaming, then washing. Soft hand and good fastness.
Discharge print|Print|Removes ground dye and can replace it with colour. Ground shade must be dischargeable; lab test first.
Plastisol print|Print|PVC or PVC-free ink film cured by heat. Opaque and bright. Check the buyer's restricted substance list.
Sublimation|Print|Disperse dye vaporises into polyester. No hand feel; needs high polyester content.
Digital (DTG/DTF)|Print|No screens, suits samples and small runs. Verify wash fastness and cracking.
Enzyme wash|Wash|Softens and gives a light used look. Control time, temperature and pH.
Stone wash|Wash|Pumice abrades denim for contrast. Check seams and hardware for damage.
Acid (snow) wash|Wash|Pumice soaked in oxidant gives high contrast. Neutralise thoroughly.
Silicone softener wash|Wash|Smooth hand and drape; may reduce absorbency.
""")

    val testing = parse("""
Colour fastness to washing|ISO 105-C06 / AATCC 61|Shade change and staining after laundering, rated on grey scale 1-5.
Colour fastness to rubbing|ISO 105-X12 / AATCC 8|Dry and wet crocking transfer to white cloth.
Colour fastness to perspiration|ISO 105-E04 / AATCC 15|Acid and alkaline sweat solutions.
Colour fastness to light|ISO 105-B02 / AATCC 16.3|Fading under xenon arc compared with blue wool references.
Dimensional stability|ISO 5077 with ISO 6330 / AATCC 135|Shrinkage after washing and drying.
Spirality / skewness|ISO 16322 / AATCC 179|Twisting of wales or seams after washing.
Pilling|ISO 12945-2 / ASTM D4970|Surface balls after Martindale rubbing, graded 1-5.
Abrasion resistance|ISO 12947 / ASTM D4966|Martindale cycles to breakdown.
Bursting strength|ISO 13938 / ASTM D3786|Knit fabric resistance to multi-directional pressure.
Tensile strength|ISO 13934 / ASTM D5034|Woven breaking force, warp and weft.
Tear strength|ISO 13937-1 / ASTM D1424|Elmendorf tear for woven fabric.
Mass per unit area|ISO 3801 / ASTM D3776|GSM. Condition the specimen before weighing.
pH of extract|ISO 3071 / AATCC 81|Skin safety; limits depend on buyer and product class.
Formaldehyde|ISO 14184-1|Chemical safety of resin finished goods.
""")

    // title = English term, tag = Bangla term, body = meaning
    val dictionary = parse("""
Yarn|সুতা|Continuous strand of fibres used for knitting or weaving.
Fibre|আঁশ / তন্তু|The basic unit of textile material.
Fabric|কাপড়|Flat textile made by knitting, weaving or bonding.
Knitting|নিটিং / বুনন|Forming fabric by interlooping yarn.
Weaving|বয়ন / তাঁত বোনা|Forming fabric by interlacing warp and weft.
Warp|টানা সুতা|Lengthwise yarns in woven fabric.
Weft|পোড়েন সুতা|Crosswise yarns in woven fabric.
Count|সুতার কাউন্ট|Number expressing yarn fineness.
Twist|পাক|Turns per unit length holding fibres together.
GSM|প্রতি বর্গমিটারে গ্রাম ওজন|Fabric mass per square metre.
Greige fabric|গ্রে কাপড়|Fabric before dyeing and finishing.
Dyeing|রং করা / ডাইং|Applying colour to fibre, yarn or fabric.
Bleaching|ব্লিচিং / সাদা করা|Removing natural colour.
Scouring|স্কাওয়ারিং / ময়লা-তেল দূর করা|Removing waxes and impurities.
Printing|ছাপা|Applying colour in a design.
Washing|ধোলাই|Wet processing for hand feel, look or cleanliness.
Shrinkage|সংকোচন|Reduction in dimensions after processing or washing.
Spirality|স্পাইরালিটি / সেলাই বেঁকে যাওয়া|Twisting of knit fabric or garment.
Colour fastness|রঙের স্থায়িত্ব|Resistance of colour to washing, rubbing and light.
Shade|রঙের মাত্রা|The particular depth and tone of a colour.
Lab dip|ল্যাব ডিপ|Small dyed swatch submitted for shade approval.
Pattern|প্যাটার্ন / নকশা ছাঁচ|Template for cutting garment parts.
Grading|গ্রেডিং|Sizing a pattern up and down.
Marker|মার্কার|Layout of pattern pieces for efficient cutting.
Cutting|কাটিং|Cutting fabric layers into parts.
Sewing|সেলাই|Joining parts with stitches.
Seam|সিম / জোড়া|Line where pieces are joined.
Finishing|ফিনিশিং|Final processes before packing.
Trims|ট্রিমস|Sewn or attached materials such as labels and zips.
Accessories|অ্যাক্সেসরিজ|Packing and supporting items.
Buyer|ক্রেতা|Company placing the order.
Supplier|সরবরাহকারী|Company supplying materials or services.
Merchandiser|মার্চেন্ডাইজার|Person coordinating an order from inquiry to shipment.
Tech pack|টেক প্যাক|Technical specification of a style.
Lead time|লিড টাইম / সরবরাহ সময়|Time from order to delivery.
Consumption|কনজাম্পশন / কাপড়ের ব্যবহার|Material needed per garment or dozen.
Wastage|অপচয়|Material lost in process.
FOB|এফওবি / জাহাজে তোলা পর্যন্ত মূল্য|Free on board price.
CM|সেলাই মজুরি (কাট অ্যান্ড মেক)|Cost of making a garment.
SMV|স্ট্যান্ডার্ড মিনিট ভ্যালু|Standard time to complete a job.
Inspection|পরিদর্শন|Checking goods against requirements.
Defect|ত্রুটি|Failure to meet the standard.
AQL|গ্রহণযোগ্য মানের সীমা|Acceptance quality limit used in sampling.
Shipment|চালান / জাহাজীকরণ|Dispatch of goods.
Invoice|ইনভয়েস / মূল্য বিবরণী|Document stating goods and price.
""")

    val libraries = listOf(
        Library("fabrics", "Fabric constructions", fabrics),
        Library("dyeing", "Dyeing and finishing", dyeing),
        Library("printing", "Printing and washing", printing),
        Library("testing", "Textile testing", testing),
        Library("dictionary", "Technical dictionary (English / বাংলা)", dictionary)
    )

    fun byKey(key: String) = libraries.first { it.key == key }
}

data class Shade(val name: String, val code: String, val hex: Long)

/** Original in-house colour names. Not Pantone references and not colour-matched to any standard. */
object ColorLibrary {
    val shades = listOf(
        "Industrial Navy" to 0xFF142B45, "Loom Charcoal" to 0xFF252B33, "Zari Gold" to 0xFFC6A76A, "Spindle Silver" to 0xFFDCE2E8,
        "Raw Cotton" to 0xFFF1EBDD, "Optic White" to 0xFFFBFCFF, "Jet Warp" to 0xFF101113, "Heather Grey" to 0xFFA7A9AC,
        "Indigo Vat" to 0xFF283A66, "Washed Denim" to 0xFF6E8CAE, "Sky Cambric" to 0xFFA9C6E2, "Teal Selvedge" to 0xFF146C6E,
        "Bottle Green" to 0xFF1E4D3A, "Olive Drill" to 0xFF6B6B3A, "Sage Lawn" to 0xFFA8B79B, "Mint Voile" to 0xFFC4E3D4,
        "Jute Khaki" to 0xFFB49B72, "Camel Flannel" to 0xFFB98552, "Rust Canvas" to 0xFFA4492C, "Terracotta" to 0xFFC56B4E,
        "Madder Red" to 0xFF9E1B32, "Signal Red" to 0xFFD0252F, "Coral Poplin" to 0xFFEE7B6B, "Blush Silk" to 0xFFEBC3C0,
        "Fuchsia Dye" to 0xFFC2367A, "Plum Velour" to 0xFF5E2A54, "Lilac Crepe" to 0xFFBBA6D0, "Royal Twill" to 0xFF2447A8,
        "Turmeric" to 0xFFE0A11B, "Marigold" to 0xFFF28C18, "Lemon Organdie" to 0xFFF4E27A, "Coffee Bean" to 0xFF4B342A
    ).mapIndexed { i, p -> Shade(p.first, "TXM-%03d".format(i + 1), p.second) }
}

object Quotes {
    private val list = listOf(
        "Approve the shade in the right light, not the convenient one.",
        "A realistic T&A today saves an air shipment later.",
        "Measure after relaxation; fabric remembers tension.",
        "Every gram of GSM has a price. Know yours.",
        "Write it down: a verbal approval is a future dispute.",
        "Quality is built at the machine and only confirmed at inspection.",
        "Book fabric early; panic has no discount.",
        "Good merchandising is follow-up with good manners.",
        "Check the tech pack twice, cut once.",
        "A clear email is faster than three corrections.",
        "Test before bulk. Always.",
        "Small wastage, multiplied by a large order, is a large number.",
        "Tell the buyer about a delay while there are still options.",
        "Consistency is the finest finish."
    )

    fun forDay(epochDay: Long): String = list[Math.floorMod(epochDay, list.size.toLong()).toInt()]
}
