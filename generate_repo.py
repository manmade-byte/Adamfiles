import re

suits = """
Men's Suit 2 Piece Double Breasted Anthracite — £499.00
Men's Suit 2 Piece, Stripe Design — £499.00
Airforce Check Suit — £499.00
Double Breasted Navy Suit Peak Lapel 2pc — £499.00
Men's Suit 3 Piece Set, 100% Wool, Striped — £499.00
Men's Suit, 2 Piece Plaided Double Breasted Beige — £499.00
Men's 3 Piece Classic Suit — £499.00
Men's 3 Piece Classic Black Suit — £499.00
Charcoal Birdseye Suit — £579.95
Ink Blue Three Piece Lounge Suit — £499.00
Men's 2 Piece Double Breasted Suit — £499.00
Navy Herringbone Suit — £579.95
Navy Tweed Check Suit — £499.95
Classic 3-Piece Navy Checkered Suit — £499.00
Men's 2 Piece Plaided Suit, Double Breasted — £499.00
Navy Blue with Multi Overcheck Suit — £499.95
Curtis Navy Twill Suit — £499.95
Blue Texture Jacket — £499.00
Men's 3 Piece Classic Beige Suit — £499.00
Black Suit, Royal Design, Red Collar — £499.00
Men's Classic Blue Check Design Suit 3 Piece Set — £499.00
Plaid 3-Piece Checked Suit — £549.95
The Navy Plain Tailored Fit — £499.00
The Midnight-Blue Wool-Blend Slim-Fit Blazer — £499.00
Men's Classic Suit 3 Piece Set — £499.00
Men's Classic Stripy Suit 3 Piece Set — £499.00
Men's 2 Piece Double Breasted Navy Suit — £499.00
Emerson Oliver Herringbone Suit — £499.95
Blue Sharkskin Suit — £579.95
Men's 2 Piece Double Beige Breasted Suit — £499.00
Classic Blue Birdseye Suit — £579.95
Silver Grey Sharkskin — £499.00
Double Breasted Grey Suit Peak Lapel 2pc — £499.00
Navy Texture Jacket — £499.00
Double Breasted Suit Peak Lapel 2pc — £499.00
Men's 2 Piece Safari Suit — £499.00
Shawl Design Double Breasted Black Suit — £499.00
Classic Check Design 3-Piece Suit — £499.00
Double Breasted Green Suit Peak Lapel 2pc — £499.00
Double Breasted Royal Blue Suit Peak Lapel 2pc — £499.00
Grey Texture Jacket — £499.00
White Suit, Royal Design, Gold & Black Collar — £499.00
Classic 3-Piece Checkered Suit — £499.00
Black Herringbone Masonic Suit — £579.95
Grey with Tan Check Suit — £499.95
The Grey Pick n Pick Classic — £499.00
Charcoal Heeringbone Suit — £579.95
Men's Suit 3 Piece Set, 100% Wool — £499.00
"""

tuxedos = """
Men's 2 Piece Double Breasted Tuxedo Suit Shawl Lapel — £499.00
Men's 3 Piece Tuxedo Stone Detailed Collar — £745.56
Elbe Menwear Black Skyblock Tuxedo — £695.95
Men's Black Suit 2 Piece Double Breasted Tuxedo — £499.00
Men's Tuxedo-Asymmetrical Satin Lapel — £499.00
Men's 3 Piece Velvet Shiny Tuxedo — £499.00
Men's Tuxedo, Black, Beaded on Shoulder — £649.95
Men's Patterned Tuxedo-Asymmetrical Satin Lapel — £499.00
Men's 2 Piece Stoned Blue Tuxedo Suit — £499.00
Double Breasted White Tuxedo with Black Collar — £499.00
Men's 3 Piece Blue-Tuxedo Black Satin Lapel — £499.00
Men's 3 Piece Black Shining Tuxedo Suit — £499.00
Cream Satin Lapel Tuxedo, 3 Piece — £549.95
Men's 2 Piece Double Breasted Beige Tuxedo Suit — £499.00
Men's Black Tuxedo, Beaded Design — £849.95
Cream & Black Beaded Tuxedo 2 Piece Luxury Set — £549.95
White & Black Beaded Tuxedo 2 Piece Luxury Set — £549.95
Men's 2 Piece Double Breasted White Tuxedo Suit — £499.00
Black Satin Lapel Tuxedo, 3 Piece — £549.95
Men's 2 Piece Double Breasted Tuxedo Suit Grey/Black — £499.95
The Black Plain Dresswear Tuxedo — £499.00
Men's 3 Piece Shining Black Tuxedo — £499.00
Men's 3 Piece Black Lapel Tuxedo Suit — £499.00
Elbe Menswear Parisian White Tuxedo Style Suit — £895.95
Floral Design 2 Piece Tuxedo Cream-Black — £499.00
Shawl Design Satin Lapel Tuxedo — £499.00
Men's 3 Piece Royal Blue Tuxedo Suit — £499.00
Double Breasted Shiny Tuxedo — £549.95
Men's 2 Piece Double Breasted Black Tuxedo Suit Shawl Lapel — £499.00
Men's Cream White Tuxedo 2 Piece, Black Collar — £499.00
White Satin Lapel Tuxedo, 3 Piece — £499.00
Tuxedo 3 Piece, Handcrafted Beaded Blazer — £595.95
Men's 2 Piece Double Breasted Navy Tuxedo Suit Shawl Lapel — £499.00
Men's 2 Piece Blue Tuxedo Shiny Suit, Stoned — £695.95
Men's Cream/Beige Tuxedo with Black Collar — £499.00
Exclusive Cream Tuxedo, 3 Piece — £549.95
Floral Design Tuxedo Red-Black — £595.95
Men's White Tuxedo-Asymmetrical Black Satin Lapel — £499.00
"""

shoes = """
Casual, Handmade, Genuine Leather Nubuck Mens Shoes Black — £79.95
Lacuzzo Penny Loafer – Dark Brown Leather — £229.56
Handmade, Genuine Leather Mens Shoes Beige/Black — £79.95
Casual, Handmade, White, Genuine Leather — £79.95
Handmade, Genuine Leather Mens Shoes Black/Grey — £79.95
Genuine Leather/Suede, Mens Sneakers — £79.95
Lacuzzo Suede Derby Shoes Beige & Brown — £229.56
Tassel Loafer — £168.99
Woven Insert Sneakers — £209.00
Contrasting Brogues — £199.00
Brogue Gibson Shoe — £45.95
Casual, Handmade, Genuine Leather Mens Shoes white/blue — £79.95
Casual, Handmade, Genuine Leather Mens Shoes Brown — £79.95
Slip-on Casual — £74.56
Men's Handmade Genuine Leather Sneakers Brown/Burgundy — £79.95
Casual Handmade Light Sole Mens Shoes Navy Blue — £79.95
Casual, Handmade, Genuine Leather Dark Navy — £79.95
Brogue Oxford Shoe — £54.95
Perforated Leather Trainers — £168.99
Grain Leather Sneakers — £199.00
Casual, Handmade, Genuine Leather Suede Brown — £79.95
Genuine Leather Suede, Casual, Handmade — £79.95
Casual Handmade, Genuine Leather, Mens Sneakers — £79.95
Genuine Leather Light Sole Mens Boots Black Buckled — £89.95
Chunky Sole Trainers — £178.99
Men's Casual Boots, Genuine Leather, Suede — £89.95
Casual Handmade, Genuine Leather inline, Light Sole Navy Blue — £79.95
Navy Patent Leather & Suede Derby — £169.00
Genuine Leather Mens Shoes White — £79.95
Casual, Handmade, Genuine Leather Nubuck Mens Shoes — £79.95
Mens Shoes Genuine Leather, white/navy blue — £79.95
Casual, Handmade, Genuine Leather Navy Blue — £79.95
Suit and Jeans Shoes — £189.00
Genuine Leather, Light Sole Mens Shoes — £79.95
Genuine Leather, Casual, Navy Blue/Yellow — £79.95
Handmade, Genuine Leather, Light Sole Mens Shoes — £79.95
Casual Handmade, Genuine Leather, Extra Light Sole — £79.95
Casual, Handmade, Genuine Leather Navy Blue/Red — £79.95
Black Patent — £45.56
Grey Tassel Loafer — £168.99
Casual, Genuine Leather Light Sole Mens Boots Black — £79.95
Genuine Leather Inline, Light Sole Mens Shoes Black — £79.95
Genuine Leather Mens Shoes Red &Black — £79.95
"""

accessories = """
Rhodium with One Jet Stone Cufflinks — £18.56
Alder Pebble Grain Leather Techbag — £219.95
Shiny Black/Grey Rhodium Finish Tie Pin — £13.95
Premium Grey Fur Felt Top Hat — £280.00
Green / Red Check Handkerchiefs — £12.50
Sage Waffle Tie and Pocket Square Pack — £22.95
Tinwell 35mm Formal Belt — £29.95
Colour-Block Leather Bi-Fold Card Holder — £24.56
Harris Tweed Gladstone Washbag — £64.95
Paisley Black Tie, Pocket Square and Tie Bar Bundle — £39.95
Rose Gold Armbands — £14.95
Grey Wool Felt Top Hat — £180.00
Pebble Grain Tabbed Wallet — £34.95
Brook 30mm Formal Belt — £19.56
Classic Wine Red Smooth Bow Tie — £13.95
Colour-Block Leather Bi-Fold Wallet — £29.95
Polished Silver Finish Carbon Fibre Hexagon Cufflinks — £17.56
Air Force Blue / Blue Handkerchiefs — £12.50
Walton Pebblegrain Leather Belt — £34.95
Harris Tweed Triangle Washbag — £64.95
Heritage Print Rutland Pocket Square — £12.50
Polka Dot Braces — £24.95
Black Silk Bow Tie — £24.95
Classic Green Smooth Bow Tie — £13.95
Wothorpe 35mm Casual Guatamalen Belt — £29.95
Rhodium Oval Groom Cufflinks — £17.56
Stripe & Pin Spot Pattern Braces — £24.95
Champagne Bottle Cufflinks — £19.95
Herringbone Pattern Braces — £24.95
Bowden Italian Feather Edge Leather Belt — £39.95
Classic Navy Smooth Bow Tie — £13.95
Oak Pebble Grain Leather Holdall — £249.95
Classic Smooth Black Tie — £16.95
City Pin Spot Silk Tie — £34.95
The Elbe Black Handmade Wool Top Hat — £125.56
Whitwell 30mm Formal Belt — £49.95
Harris Tweed Holdall — £199.95
Rhodium Finish Oval Rim Carbon Fibre Cufflinks — £16.95
Dress Stud & Cufflink Set Black/Silver — £34.95
Rose Gold Finish Circle Cufflinks with Gunmetal Rim — £18.56
35mm Regimental Stripe Brace — £29.95
Glaston 34mm Casual Leather Belt — £34.56
Gunmetal Armbands — £14.95
Holt 30mm Casual Belt — £24.95
Blakeney 35mm Casual Belt — £24.95
The ELBE Black Melusine Fur Felt Top Hat — £499.00
Pebble Grain Leather Wallet with Saffiano Texture Panels — £34.95
Individual Colour Plain 35mm Brace — £24.95
Plain Waffle Microfibre Tie — £19.95
Fleur de Lys Gilt Finish Cufflinks — £19.56
Navy Waffle Tie and Heritage Pocket Square with Tie Bar Bundle — £39.95
Round Black Silver Finish Dress Studs Gift Set — £24.50
35 mm Combination Brace - Black — £39.95
Blue/White Check Handkerchiefs — £12.50
Navy Waffle Tie and Pocket Square Pack — £22.95
Burghley 35mm Formal Belt — £24.95
Original Textured Silk Bow Tie - Navy — £24.95
Union Jack Cufflinks — £18.95
Round Onyx and Silver Finished Cufflinks — £18.56
Heritage Print Rutland Tie — £24.95
35mm Plain Braces — £24.95
Dusk Green Velvet Bow Tie — £17.95
Harris Tweed Briefcase — £184.95
Original Textured Silk Tie — £34.95
Ashwell Italian Leather Belt — £25.56
Rhodium Finish Hash Rectangle Centre Tie Clip — £13.95
Round Rhodium and Black Finish Cufflinks — £16.95
Brushed Silver Finish Shiny Striped Tie Clip — £13.95
Black Spot/Grey Check Handkerchiefs — £12.50
Gilt Armbands — £14.95
Sheringham Chevron Weave Elastic Web Belt — £22.56
Gun Metal Gear Knob Cufflinks — £17.56
Silver Armbands — £14.95
Dusk Burgundy Velvet Bow Tie — £17.95
Waterloo Plain Leather Glove with Elasticated Wrist — Sale £39.95 (was £49.95)
Spirit Knitted Tie — £29.95
Classic Black Smooth Bow Tie — £13.95
Harris Tweed Wallet — £29.95
Round MOP Effect Gilt Finish Dress Studs Gift Set — £24.50
Circle with Silver and Gunmetal Centred Lattice Cufflinks — £17.95
Rhodium Oval Best Man Cufflinks — £17.56
Round Gilt and White Finish Cufflinks — £16.95
Rhodium Oval Grooms Father Cufflinks — £17.56
Tartan Braces — £29.95
Navy Heritage Print Tie and Pocket Square Bundle — £29.95
Dusk Black Velvet Bow Tie — £17.95
Henley Striped Microfibre Tie — £19.95
Link Brush Rhodium/Brush Gold — £17.56
Rutland Heritage Print Cotton Handkerchief Set — £12.50
District Leather Glove with Knitted Writst — Sale £34.56 (was £39.95)
Aylsham Cornrow Elastic Web Belt — £22.56
Lindley Reversible Leather Belt — £29.95
Tropical/Monroe 35mm Braces — £19.56
Halstead Reversible Leather Belt — £34.95
25mm Braid End Plain Brace — £19.95
Vintage Check Pony Style Flat Cap — £19.95
Black Armbands — £14.95
Sibson Reversible Formal Leather Belt — £22.56
25 mm Plain Ribbed Brace — £24.95
Dress Stud & Cufflink Set Black/Gilt — £34.95
Waxed Canvas Wallet — £22.56
Ravenstone Matt Finish Leather Belt — £24.95
8 Panel Marl Tweed Flat Cap - Grey — £19.95
Arnesby Premium Suede Belt — £29.95
Plain Waffle Pocket Square — £12.50
Navy Foulard Tie, Waffle Pocket Square and Tie Bar Bundle — £29.95
Paisley Teardrop Black Tie — £19.95
White Heritage Print Tie and Pocket Square Bundle — £29.95
Rhodium Oval Usher Cufflinks — £17.56
Portrait Card Holder — £19.95
Light Blue/Blue Check Handkerchiefs — £12.50
Diamond Pattern Braces — £24.95
Black Silk Twill Bow To Tie — £22.56
Elm Pebble Grain Leather Backpack — Sale £169.95 (was £189.95)
Square Silver and Rose Gold Finish Cufflinks — £17.95
Lion Rampant Cufflinks — £16.95
Dusk Navy Velvet Bow Tie — £17.95
Foulard Embroidered Tie — £24.95
"""

def parse(text):
    items = []
    for line in text.strip().split('\n'):
        line = line.strip()
        if not line: continue
        match = re.search(r'—\s*(?:Sale\s*)?£([\d.]+)', line)
        price = float(match.group(1))
        name = line.split('—')[0].strip()
        items.append((name, price))
    return items

s_list = parse(suits)
t_list = parse(tuxedos)
sh_list = parse(shoes)
a_list = parse(accessories)

def get_suit_subcat(name):
    n = name.lower()
    if '3 piece' in n or '3-piece' in n or '3pc' in n: return 'Three Piece Suits'
    if 'overcoat' in n or 'coat' in n: return 'Overcoats'
    if 'herringbone' in n or 'tweed' in n: return 'Tweed Suits'
    if 'check' in n or 'birdseye' in n or 'plaided' in n: return 'Check Suits'
    if 'double breasted' in n or '2 piece' in n or '2-piece' in n or '2pc' in n: return 'Two Piece Suits'
    return 'Plain Suits'

def get_tux_subcat(name):
    n = name.lower()
    if 'velvet' in n: return 'Velvet Tuxedos'
    if 'white' in n or 'cream' in n or 'beige' in n: return 'White Tuxedos'
    if 'black tie' in n: return 'Black Tie'
    return 'Dinner Suits'

def get_shoe_subcat(name):
    n = name.lower()
    if 'sneakers' in n or 'trainers' in n: return 'Trainers'
    if 'boots' in n: return 'Boots'
    if 'lacuzzo' in n: return 'Lacuzzo Shoes'
    if 'oxford' in n or 'gibson' in n: return 'Oxford Shoes'
    if 'derby' in n or 'brogues' in n: return 'Derby Shoes'
    if 'loafer' in n or 'slip-on' in n: return 'Loafers'
    return 'Casual Shoes'

def get_acc_subcat(name):
    n = name.lower()
    if 'bow tie' in n or 'bow to tie' in n: return 'Bow Ties'
    if 'wallet' in n or 'card holder' in n: return 'Wallets'
    if 'harris tweed' in n and ('bag' in n or 'holdall' in n or 'briefcase' in n or 'washbag' in n): return 'Harris Tweed Bags'
    if 'bag' in n or 'holdall' in n or 'backpack' in n or 'briefcase' in n or 'washbag' in n or 'techbag' in n: return 'Bags'
    if 'belt' in n: return 'Belts'
    if 'top hat' in n or 'cap' in n: return 'Top Hats'
    if 'cufflink' in n or 'tie pin' in n or 'tie clip' in n or 'stud' in n: return 'Cufflinks & Tie Clips'
    if 'handkerchief' in n or 'pocket square' in n or 'tie' in n: return 'Ties & Pocket Squares'
    if 'brace' in n or 'armband' in n or 'glove' in n: return 'Braces'
    return 'General Accessories'

def sanitize_id(prefix, name):
    clean = re.sub(r'[^a-zA-Z0-9]+', '_', name.lower()).strip('_')
    return f"{prefix}_{clean}"

kotlin_lines = []

for idx, (name, price) in enumerate(s_list, 1):
    sub = get_suit_subcat(name)
    item_id = sanitize_id("suit", name)
    hire = round(price * 0.25, 2)
    img = "img_suit_navy_db_1785945029475" if "navy" in name.lower() or "blue" in name.lower() else "img_suit_anthracite_pinstripe_1785946759385"
    sku = f"SUIT-{idx:03d}"
    line = f'            InventoryItem(id = "{item_id}", name = "{name}", category = "Suits", subcategory = "{sub}", hirePrice = {hire}, retailPrice = {price}, stockLevel = 12, imageResName = "{img}", availableSizes = "38R, 40R, 42R, 44R", sku = "{sku}", tags = "suit, {sub.lower()}"),'
    kotlin_lines.append(line)

for idx, (name, price) in enumerate(t_list, 1):
    sub = get_tux_subcat(name)
    item_id = sanitize_id("tux", name)
    hire = round(price * 0.25, 2)
    img = "img_tuxedo_black_1785379117518"
    sku = f"TUX-{idx:03d}"
    line = f'            InventoryItem(id = "{item_id}", name = "{name}", category = "Tuxedos", subcategory = "{sub}", hirePrice = {hire}, retailPrice = {price}, stockLevel = 10, imageResName = "{img}", availableSizes = "38R, 40R, 42R, 44R", sku = "{sku}", tags = "tuxedo, {sub.lower()}"),'
    kotlin_lines.append(line)

for idx, (name, price) in enumerate(sh_list, 1):
    sub = get_shoe_subcat(name)
    item_id = sanitize_id("shoe", name)
    hire = round(price * 0.35, 2)
    img = "img_accessories_set_1785379147263"
    sku = f"SHOE-{idx:03d}"
    line = f'            InventoryItem(id = "{item_id}", name = "{name}", category = "Shoes", subcategory = "{sub}", hirePrice = {hire}, retailPrice = {price}, stockLevel = 15, imageResName = "{img}", availableSizes = "UK 7, UK 8, UK 9, UK 10, UK 11", sku = "{sku}", tags = "shoes, {sub.lower()}"),'
    kotlin_lines.append(line)

for idx, (name, price) in enumerate(a_list, 1):
    sub = get_acc_subcat(name)
    item_id = sanitize_id("acc", name)
    hire = round(price * 0.35, 2)
    img = "img_accessories_set_1785379147263"
    sku = f"ACC-{idx:03d}"
    line = f'            InventoryItem(id = "{item_id}", name = "{name}", category = "Accessories", subcategory = "{sub}", hirePrice = {hire}, retailPrice = {price}, stockLevel = 20, imageResName = "{img}", availableSizes = "One Size", sku = "{sku}", isAccessory = true, tags = "accessory, {sub.lower()}"),'
    kotlin_lines.append(line)

print("Generated lines count:", len(kotlin_lines))
with open("generated_items.txt", "w") as f:
    f.write("\n".join(kotlin_lines))
