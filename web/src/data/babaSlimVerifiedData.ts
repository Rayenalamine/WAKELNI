export type VerificationCatalogStatus =
  | 'VERIFIED_PUBLIC_INFORMATION'
  | 'OWNER_CONFIRMED'
  | 'PENDING_OWNER_PERMISSION'
  | 'MENU_NOT_VERIFIED';

export interface VerifiedMenuItemSeed {
  id: string;
  name: string;
  description: string;
  price: number;
  category: string;
  available: boolean;
  sourceUrl: string;
  verifiedAt: string;
  imageUrl?: string;
  ingredients: string[];
  ingredientsVerified: boolean;
  priceConflict?: boolean;
  priceNote?: string;
}

export interface VerifiedRestaurantSeed {
  id: string;
  name: string;
  description: string;
  cuisineType: string;
  address: string;
  phone: string;
  openingHours: string;
  location: { lat: number; lng: number };
  status: VerificationCatalogStatus;
  isPartner: false;
  qaSimulationOnly: true;
  sourceUrl: string;
  verifiedAt: string;
  menuType: 'BURGER' | 'PIZZA' | 'NONE';
  coverUrl?: string;
}

const IMG = {
  steakBurger: 'https://www.themealdb.com/images/media/meals/44bzep1761848278.jpg',
  koftaBurger: 'https://www.themealdb.com/images/media/meals/lgmnff1763789847.jpg',
  cheeseBurger: 'https://www.themealdb.com/images/media/meals/k420tj1585565244.jpg',
  chickenBurger: 'https://www.themealdb.com/images/media/meals/vdwloy1713225718.jpg',
  margheritaPizza: 'https://www.themealdb.com/images/media/meals/x0lk931587671540.jpg',
  meatPizza: 'https://www.themealdb.com/images/media/meals/wf49qs1763075222.jpg',
  classicPizza: 'https://www.themealdb.com/images/media/meals/lrfdwz1764438393.jpg',
  fries: 'https://www.themealdb.com/images/media/meals/j223gc1784579841.jpg',
  wrapRoast: 'https://www.themealdb.com/images/media/meals/swo87v1763595282.jpg',
  wrapSpicy: 'https://www.themealdb.com/images/media/meals/jyylmo1763790808.jpg',
  wingsCrispy: 'https://www.themealdb.com/images/media/meals/feh9k21784665694.jpg',
  wingsGarlic: 'https://www.themealdb.com/images/media/meals/4hzyvq1763792564.jpg',
  cheeseSticks: 'https://www.themealdb.com/images/media/meals/7i6csk1780094394.jpg',
};

export const BABA_SLIM_LOCATIONS: VerifiedRestaurantSeed[] = [
  {
    id: 'qa-baba-slim-burger-houmt-souk',
    name: 'BABA SLIM BURGER — Houmt Souk',
    description: 'Burgers signatures au pain fait maison, gamme Zemni et wraps.',
    cuisineType: 'Burgers',
    address: 'Avenue du 14 Janvier 2011 (Salah Ben Youssef), Houmt Souk, Djerba',
    phone: '28 620 466',
    openingHours: 'Sam.–Jeu. 11:30–22:00 | Ven. 17:00–23:00',
    location: { lat: 33.8758, lng: 10.8575 },
    status: 'PENDING_OWNER_PERMISSION',
    isPartner: false,
    qaSimulationOnly: true,
    sourceUrl: 'https://babaslim.com/restaurants.html',
    verifiedAt: '2026-12-01',
    menuType: 'BURGER',
    coverUrl: IMG.steakBurger,
  },
  {
    id: 'qa-baba-slim-pizza-houmt-souk',
    name: 'BABA SLIM PIZZA — Houmt Souk',
    description: 'Pizzas artisanales 30 cm, Mega 4x4 40 cm et mini pizzas carrées face à la mer.',
    cuisineType: 'Pizza',
    address: 'Corniche Houmet Souk, Djerba',
    phone: '27 584 573',
    openingHours: 'Sam.–Jeu. 11:30–22:00 | Ven. 17:00–23:00',
    location: { lat: 33.8825, lng: 10.8562 },
    status: 'PENDING_OWNER_PERMISSION',
    isPartner: false,
    qaSimulationOnly: true,
    sourceUrl: 'https://babaslim.com/restaurants.html',
    verifiedAt: '2026-12-01',
    menuType: 'PIZZA',
    coverUrl: IMG.margheritaPizza,
  },
  {
    id: 'qa-baba-slim-pizza-midoun',
    name: 'BABA SLIM PIZZA — Midoun',
    description: 'Pizzas au four à chaîne 100% mozzarella et pâte maturée à Midoun.',
    cuisineType: 'Pizza',
    address: 'Rue Ouled Amor, Midoun, Djerba',
    phone: '48 256 795',
    openingHours: 'Sam.–Jeu. 11:30–22:00 | Ven. 17:00–23:00',
    location: { lat: 33.8081, lng: 10.9923 },
    status: 'PENDING_OWNER_PERMISSION',
    isPartner: false,
    qaSimulationOnly: true,
    sourceUrl: 'https://babaslim.com/restaurants.html',
    verifiedAt: '2026-12-01',
    menuType: 'PIZZA',
    coverUrl: IMG.meatPizza,
  },
  {
    id: 'qa-baba-slim-burger-zarzis',
    name: 'BABA SLIM BURGER — Zarzis',
    description: 'Burgers signatures, tenders croustillants, wraps et frites maison à Zarzis.',
    cuisineType: 'Burgers',
    address: 'Km 3, Route de Djerba, Zarzis',
    phone: '21 152 047',
    openingHours: 'Sam.–Jeu. 11:30–22:00 | Ven. 17:00–23:00',
    location: { lat: 33.524, lng: 11.092 },
    status: 'PENDING_OWNER_PERMISSION',
    isPartner: false,
    qaSimulationOnly: true,
    sourceUrl: 'https://babaslim.com/restaurants.html',
    verifiedAt: '2026-12-01',
    menuType: 'BURGER',
    coverUrl: IMG.cheeseBurger,
  },
];

const DRINKS_MENU: VerifiedMenuItemSeed[] = [
  { id: 'bs-drink-coca', name: 'Coca Cola', description: 'Canette de 24 cl.', price: 2.5, category: 'Boissons', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', ingredients: [], ingredientsVerified: false, priceConflict: true, priceNote: 'babaslim.com omits HTML price; 2.500 TND QA reference' },
  { id: 'bs-drink-coca-zero', name: 'Coca Cola Zero', description: 'Sans sucre, canette de 24 cl.', price: 2.5, category: 'Boissons', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', ingredients: [], ingredientsVerified: false, priceConflict: true, priceNote: 'babaslim.com omits HTML price' },
  { id: 'bs-drink-fanta', name: 'Fanta', description: 'Canette de 24 cl.', price: 2.5, category: 'Boissons', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', ingredients: [], ingredientsVerified: false, priceConflict: true },
  { id: 'bs-drink-apla', name: 'Apla', description: 'Canette de 24 cl.', price: 2.5, category: 'Boissons', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', ingredients: [], ingredientsVerified: false, priceConflict: true },
  { id: 'bs-drink-boga-lim', name: 'Boga Lim', description: 'Canette de 24 cl.', price: 2.5, category: 'Boissons', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', ingredients: [], ingredientsVerified: false, priceConflict: true },
  { id: 'bs-drink-boga-cidre', name: 'Boga Cidre', description: 'Canette de 24 cl.', price: 2.5, category: 'Boissons', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', ingredients: [], ingredientsVerified: false, priceConflict: true },
  { id: 'bs-drink-orangina', name: 'Orangina', description: 'Canette de 24 cl.', price: 2.5, category: 'Boissons', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', ingredients: [], ingredientsVerified: false, priceConflict: true },
  { id: 'bs-drink-eau', name: 'Eau minerale', description: 'Eau minerale naturelle 1L.', price: 1.5, category: 'Boissons', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', ingredients: [], ingredientsVerified: false, priceConflict: true },
];

export const BABA_SLIM_BURGER_MENU: VerifiedMenuItemSeed[] = [
  { id: 'bs-steakhouse', name: 'STEAKHOUSE', description: '100 gr steak hache, mayo, BBQ, salade, crispy onions, bacon et cheddar.', price: 10.5, category: 'Signatures', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.steakBurger, ingredients: ['100 gr steak haché', 'mayo', 'sauce BBQ', 'salade', 'crispy onions', 'bacon', 'cheddar'], ingredientsVerified: true, priceConflict: true, priceNote: '10.50 TND historical vs ~14.50 TND on Njiblek; babaslim.com omits price' },
  { id: 'bs-chickenhouse', name: 'CHICKENHOUSE', description: 'Mayo, BBQ, salade, crispy onions, 4 tenders et cheddar.', price: 11.0, category: 'Signatures', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.chickenBurger, ingredients: ['mayo', 'sauce BBQ', 'salade', 'crispy onions', '4 tenders', 'cheddar'], ingredientsVerified: true, priceConflict: true, priceNote: '11.00 TND historical vs ~15.00 TND on Njiblek' },
  { id: 'bs-big-beef', name: 'BIG BEEF', description: 'Sauce burger, salade, oignons, cornichons, steak hache et cheddar.', price: 12.0, category: 'Signatures', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.koftaBurger, ingredients: ['sauce burger', 'salade', 'oignons', 'cornichons', 'steak haché', 'cheddar'], ingredientsVerified: true, priceConflict: true, priceNote: '~12.00 TND on Njiblek; babaslim.com omits price' },
  { id: 'bs-double-cheese', name: 'DOUBLE CHEESE', description: 'Deux steaks de 45 gr, cheddar, ketchup, moutarde americaine et oignons.', price: 8.0, category: 'Burgers', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.cheeseBurger, ingredients: ['2x steak 45 gr', 'cheddar', 'ketchup', 'moutarde américaine', 'oignons'], ingredientsVerified: true, priceConflict: true, priceNote: '8.00 TND historical vs 10–12 TND on Njiblek' },
  { id: 'bs-double-chicken', name: 'DOUBLE CHICKEN', description: 'Pain fait maison, salade, oignons, mayonnaise, harissa, poulet grille et cheddar.', price: 8.0, category: 'Burgers', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.chickenBurger, ingredients: ['pain fait maison', 'salade', 'oignons', 'mayonnaise', 'harissa', 'poulet grillé', 'cheddar'], ingredientsVerified: true },
  { id: 'bs-crispy', name: 'CRISPY', description: 'Pain sesame, salade, oignons, mayo, sauce BBQ, cheddar et 3 poulets panes.', price: 8.0, category: 'Burgers', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.wingsCrispy, ingredients: ['pain sésame', 'salade', 'oignons', 'mayo', 'sauce BBQ', 'cheddar', '3 poulets panés'], ingredientsVerified: true },
  { id: 'bs-royal', name: 'ROYAL', description: 'Pain fait maison, 110 gr steak hache, ketchup, moutarde, oignons, cornichons et cheddar.', price: 8.0, category: 'Burgers', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.steakBurger, ingredients: ['pain fait maison', '110 gr steak haché', 'ketchup', 'moutarde', 'oignons', 'cornichons', 'cheddar'], ingredientsVerified: true },
  { id: 'bs-zemni-steak', name: 'Zemni Steak', description: 'Pain fait maison, salade, oignons, mayonnaise, harissa, steak de boeuf et cheddar.', price: 8.0, category: 'Zemni', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.koftaBurger, ingredients: ['pain fait maison', 'salade', 'oignons', 'mayonnaise', 'harissa', 'steak de boeuf', 'cheddar'], ingredientsVerified: true },
  { id: 'bs-zemni-chicken', name: 'Zemni Chicken', description: 'Pain fait maison, salade, oignons, mayonnaise, harissa, poulet grille et cheddar.', price: 7.0, category: 'Zemni', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.chickenBurger, ingredients: ['pain fait maison', 'salade', 'oignons', 'mayonnaise', 'harissa', 'poulet grillé', 'cheddar'], ingredientsVerified: true },
  { id: 'bs-zemni-pane', name: 'Zemni Pane', description: 'Pain fait maison, salade, oignons, mayonnaise, harissa, poulet pane et cheddar.', price: 7.5, category: 'Zemni', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.cheeseBurger, ingredients: ['pain fait maison', 'salade', 'oignons', 'mayonnaise', 'harissa', 'poulet pané', 'cheddar'], ingredientsVerified: true },
  { id: 'bs-wrap-pane', name: "P'TIT WRAP PANE", description: 'Mayo, salade, oignons et cheddar dans un wrap pane.', price: 8.0, category: "P'tit Wrap", available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.wrapSpicy, ingredients: ['mayo', 'salade', 'oignons', 'cheddar', 'poulet pané'], ingredientsVerified: true },
  { id: 'bs-wrap-steak', name: "P'TIT WRAP STEAK", description: 'Sauce burger, salade, oignons et cheddar dans un wrap steak.', price: 8.5, category: "P'tit Wrap", available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.wrapRoast, ingredients: ['sauce burger', 'salade', 'oignons', 'cheddar', 'steak'], ingredientsVerified: true },
  { id: 'bs-saghroun', name: 'Menu Saghroun', description: 'Pain, steak et ketchup ou tenders, servis avec frites et jus.', price: 9.0, category: 'Menu enfant', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.cheeseBurger, ingredients: ['pain', 'steak ou tenders', 'ketchup', 'frites', 'jus'], ingredientsVerified: true },
  { id: 'bs-nuggets', name: 'Nuggets', description: '4 pieces nuggets de poulet.', price: 4.0, category: 'Accompagnements', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.wingsGarlic, ingredients: ['4 pièces nuggets de poulet'], ingredientsVerified: true },
  { id: 'bs-frites', name: 'Frites', description: 'Frites de qualite premium.', price: 2.5, category: 'Accompagnements', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.fries, ingredients: [], ingredientsVerified: false },
  { id: 'bs-tenders-3', name: 'Tenders x3', description: '3 pieces de poulet pane.', price: 5.0, category: 'Accompagnements', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.wingsCrispy, ingredients: ['3 pièces de poulet pané'], ingredientsVerified: true },
  { id: 'bs-tenders-6', name: 'Tenders x6', description: '6 pieces de poulet pane.', price: 9.0, category: 'Accompagnements', available: true, sourceUrl: 'https://babaslim.com/menu-burger', verifiedAt: '2026-12-01', imageUrl: IMG.wingsGarlic, ingredients: ['6 pièces de poulet pané'], ingredientsVerified: true },
  ...DRINKS_MENU,
];

export const BABA_SLIM_PIZZA_MENU: VerifiedMenuItemSeed[] = [
  { id: 'bs-pz-tonata', name: 'Pizza Tonata', description: 'Sauce tomate, mozzarella, thon, poivrons, oignons, champignons et olives.', price: 16.5, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.classicPizza, ingredients: ['sauce tomate', 'mozzarella', 'thon', 'poivrons', 'oignons', 'champignons', 'olives'], ingredientsVerified: true, priceConflict: true, priceNote: '16.50–22.50 TND third-party listings; babaslim.com omits price' },
  { id: 'bs-pz-jambon', name: 'Pizza Classic Jambon', description: 'Sauce tomate, mozzarella 100% lait et jambon de dinde.', price: 13.5, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.margheritaPizza, ingredients: ['sauce tomate', 'mozzarella 100% lait', 'jambon de dinde'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-thon', name: 'Pizza Classic Thon', description: 'Sauce tomate, mozzarella 100% lait, thon et olives.', price: 15.0, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.classicPizza, ingredients: ['sauce tomate', 'mozzarella 100% lait', 'thon', 'olives'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-texmex', name: 'Pizza TEX-MEX', description: 'Sauce tomate, ahrouss, mozzarella, poivrons, oignons, piment, olives et filet de poulet.', price: 16.5, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.meatPizza, ingredients: ['sauce tomate', 'ahrouss', 'mozzarella', 'poivrons', 'oignons', 'piment', 'olives', 'filet de poulet'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-pepperoni', name: 'Pizza Pepperoni', description: 'Sauce tomate, mozzarella 100% lait et chorizo de boeuf.', price: 15.0, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.meatPizza, ingredients: ['sauce tomate', 'mozzarella 100% lait', 'chorizo de boeuf'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-supreme', name: 'Pizza Supreme', description: 'Creme fraiche, mozzarella, oignons, champignons, filet de poulet et origan.', price: 15.0, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.margheritaPizza, ingredients: ['crème fraîche', 'mozzarella', 'oignons', 'champignons', 'filet de poulet', 'origan'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-texane', name: 'Pizza Texane', description: 'Sauce tomate, mozzarella, champignons, oignons, poivrons et viande hachee.', price: 16.0, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.meatPizza, ingredients: ['sauce tomate', 'mozzarella', 'champignons', 'oignons', 'poivrons', 'viande hachée'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-reine', name: 'Pizza La Reine', description: 'Sauce tomate, mozzarella, champignons et jambon de dinde.', price: 14.0, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.classicPizza, ingredients: ['sauce tomate', 'mozzarella', 'champignons', 'jambon de dinde'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-veg', name: 'Pizza Vegetarienne', description: 'Sauce tomate, mozzarella, oignons, champignons, poivrons et olives.', price: 13.5, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.margheritaPizza, ingredients: ['sauce tomate', 'mozzarella', 'oignons', 'champignons', 'poivrons', 'olives'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-grilled', name: 'Pizza Grilled', description: 'Creme fraiche, mozzarella, poulet grille, oignons, champignons et olives.', price: 16.0, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.classicPizza, ingredients: ['crème fraîche', 'mozzarella', 'poulet grillé', 'oignons', 'champignons', 'olives'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-4fromages', name: 'Pizza 4 Fromages', description: 'Sauce tomate ou creme fraiche, mozzarella, scamorza, enotria et gorgonzola.', price: 17.5, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.margheritaPizza, ingredients: ['sauce tomate ou crème fraîche', 'mozzarella', 'scamorza', 'enotria', 'gorgonzola'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-master', name: 'Pizza Master', description: 'Sauce tomate harra, mozzarella, cheddar, champignons, oignons et viande hachee.', price: 17.5, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.meatPizza, ingredients: ['sauce tomate harra', 'mozzarella', 'cheddar', 'champignons', 'oignons', 'viande hachée'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-mushroom', name: 'Pizza Mushroom', description: 'Crème fraîche, mozzarella, bœuf haché, oignons, champignons et sauce maison.', price: 17.0, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.classicPizza, ingredients: ['crème fraîche', 'mozzarella', 'boeuf haché', 'oignons', 'champignons', 'sauce maison'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-tonamex', name: 'Pizza Tona-Mex', description: 'Creme fraiche, ahrouss, thon, mozzarella, poivrons, oignons, piment et olives.', price: 17.0, category: 'Standard 30 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.meatPizza, ingredients: ['crème fraîche', 'ahrouss', 'thon', 'mozzarella', 'poivrons', 'oignons', 'piment', 'olives'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-mega', name: 'MEGA 4x4', description: 'Personnalisez votre pizza 4x4 en choisissant 4 recettes de la carte actuelle.', price: 28.0, category: 'Pizza familiale 40 cm', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.meatPizza, ingredients: ['4 recettes au choix de la carte'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-car-supreme', name: 'Pizza Carree Supreme', description: 'Creme fraiche, mozzarella, poulet, oignons, champignons et origan.', price: 9.0, category: 'Mini pizza carree', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.margheritaPizza, ingredients: ['crème fraîche', 'mozzarella', 'poulet', 'oignons', 'champignons', 'origan'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-car-tonata', name: 'Pizza Carree Tonata', description: 'Sauce tomate, mozzarella, thon, oignons, champignons, poivrons et olives.', price: 9.5, category: 'Mini pizza carree', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.classicPizza, ingredients: ['sauce tomate', 'mozzarella', 'thon', 'oignons', 'champignons', 'poivrons', 'olives'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-car-veg', name: 'Pizza Carree Vegetarienne', description: 'Sauce tomate, mozzarella, oignons, champignons, poivrons et olives.', price: 8.5, category: 'Mini pizza carree', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.margheritaPizza, ingredients: ['sauce tomate', 'mozzarella', 'oignons', 'champignons', 'poivrons', 'olives'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-car-thon', name: 'Pizza Carree Classic Thon', description: 'Sauce tomate, mozzarella, thon et olives.', price: 8.5, category: 'Mini pizza carree', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.classicPizza, ingredients: ['sauce tomate', 'mozzarella', 'thon', 'olives'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-car-texmex', name: 'Pizza Carree TEXMEX', description: 'Sauce tomate harra, mozzarella, piments, oignons, olives et poulet.', price: 9.5, category: 'Mini pizza carree', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.meatPizza, ingredients: ['sauce tomate harra', 'mozzarella', 'piments', 'oignons', 'olives', 'poulet'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-car-pep', name: 'Pizza Carree Pepperoni', description: 'Sauce tomate, mozzarella et chorizo.', price: 9.0, category: 'Mini pizza carree', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.meatPizza, ingredients: ['sauce tomate', 'mozzarella', 'chorizo'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-car-reine', name: 'Pizza Carree La Reine', description: 'Sauce tomate, mozzarella, champignons et jambon.', price: 8.5, category: 'Mini pizza carree', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.classicPizza, ingredients: ['sauce tomate', 'mozzarella', 'champignons', 'jambon'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-car-master', name: 'Pizza Carree Master', description: 'Sauce tomate harra, mozzarella, cheddar, champignons, oignons et viande hachee.', price: 10.0, category: 'Mini pizza carree', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.meatPizza, ingredients: ['sauce tomate harra', 'mozzarella', 'cheddar', 'champignons', 'oignons', 'viande hachée'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-car-jambon', name: 'Pizza Carree Jambon', description: 'Sauce tomate, mozzarella et jambon.', price: 8.0, category: 'Mini pizza carree', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.margheritaPizza, ingredients: ['sauce tomate', 'mozzarella', 'jambon'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-car-texane', name: 'Pizza Carree Texane', description: 'Sauce tomate, mozzarella, champignons, oignons, poivrons et viande hachee.', price: 9.5, category: 'Mini pizza carree', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.meatPizza, ingredients: ['sauce tomate', 'mozzarella', 'champignons', 'oignons', 'poivrons', 'viande hachée'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-wings', name: 'Chicken Wings', description: '5 pieces servies avec un petit pain.', price: 7.5, category: 'Accompagnements', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.wingsCrispy, ingredients: ['5 pièces ailes de poulet', 'petit pain'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-potatos', name: "Potato's", description: 'Pommes de terre assaisonnees, dorees et croustillantes.', price: 3.5, category: 'Accompagnements', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.fries, ingredients: ['pommes de terre assaisonnées'], ingredientsVerified: true, priceConflict: true },
  { id: 'bs-pz-cheesy', name: 'Cheesy Bread', description: "Sauce a l'ail, mozzarella et origan.", price: 5.5, category: 'Accompagnements', available: true, sourceUrl: 'https://babaslim.com/menu-pizza.html', verifiedAt: '2026-12-01', imageUrl: IMG.cheeseSticks, ingredients: ["sauce à l'ail", 'mozzarella', 'origan'], ingredientsVerified: true, priceConflict: true },
  ...DRINKS_MENU,
];
