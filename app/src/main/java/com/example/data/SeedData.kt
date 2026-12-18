package com.example.data

object CafeConstants {
    const val REQUIRED_DOWNPAYMENT = 500.0
    const val EDIT_WINDOW_MILLIS = 48L * 60L * 60L * 1000L // Exactly 48 hours before event
    const val BOOTSTRAPPED_OWNER_EMAIL = "zachkerytian@gmail.com"

    val EVENT_TYPES = listOf(
        "Birthday",
        "Wedding",
        "Anniversary",
        "Christening",
        "Reunion",
        "Corporate Event",
        "Other"
    )

    val TIME_SLOTS = listOf(
        "09:00 AM",
        "12:00 PM",
        "03:00 PM",
        "06:00 PM"
    )

    val PAYMENT_METHODS = listOf("GCash", "Maya", "Bank Transfer")

    val CANONICAL_BRANCHES: List<Branch> = listOf(
        Branch(
            branchId = "loreto",
            branchName = "Loreto",
            address = "Poblacion, Loreto, Agusan del Sur",
            contactNumber = "+63 917 550 1101",
            imageKey = "branch_venue",
            operatingHours = "8:00 AM - 10:00 PM",
            isActive = true
        ),
        Branch(
            branchId = "nabunturan",
            branchName = "Nabunturan",
            address = "Poblacion, Nabunturan, Davao de Oro",
            contactNumber = "+63 917 550 1102",
            imageKey = "welcome_cafe",
            operatingHours = "8:00 AM - 10:00 PM",
            isActive = true
        ),
        Branch(
            branchId = "sta_josefa",
            branchName = "Sta. Josefa",
            address = "Poblacion, Sta. Josefa, Agusan del Sur",
            contactNumber = "+63 917 550 1103",
            imageKey = "event_package",
            operatingHours = "8:00 AM - 9:30 PM",
            isActive = true
        ),
        Branch(
            branchId = "bunawan",
            branchName = "Bunawan",
            address = "National Highway, Bunawan, Agusan del Sur",
            contactNumber = "+63 917 550 1104",
            imageKey = "corporate_event",
            operatingHours = "8:00 AM - 10:00 PM",
            isActive = true
        ),
        Branch(
            branchId = "trento",
            branchName = "Trento",
            address = "Poblacion, Trento, Agusan del Sur",
            contactNumber = "+63 917 550 1105",
            imageKey = "branch_venue",
            operatingHours = "8:00 AM - 10:00 PM",
            isActive = true
        ),
        Branch(
            branchId = "san_francisco",
            branchName = "San Francisco",
            address = "Center Island, San Francisco, Agusan del Sur",
            contactNumber = "+63 917 550 1106",
            imageKey = "welcome_cafe",
            operatingHours = "7:30 AM - 10:30 PM",
            isActive = true
        )
    )

    fun starterPackagesForBranch(branch: Branch): List<EventPackage> {
        val bId = branch.branchId
        val bCode = branch.branchName

        val commonFoodAddOns = listOf(
            AddOnItem("Reserved Cafe Dining Area (3 hrs)", 1500.0),
            AddOnItem("Custom Celebration Cake (8-inch)", 950.0),
            AddOnItem("Iced Coffee & Juice Pitcher Set (10 pax)", 850.0),
            AddOnItem("Balloon & Table Styling", 1200.0)
        )
        val foodTerms = "Mandatory ₱500 downpayment required upon booking; branch admin verifies payment before confirmation. Modifications permitted up to 48 hours before event date."

        return listOf(
            EventPackage(
                packageId = "seed_${bId}_bilao_3_999",
                branchId = bId,
                packageName = "3 Medium Bilao Set",
                description = "Lifetime Cafe $bCode 3 Medium Bilao celebration bundle featuring crisp fried chicken, lumpia, and sotanghon guisado.",
                price = 999.0,
                guestCapacity = 15,
                flexibleGuests = true,
                extraGuestPrice = 180.0,
                inclusions = listOf(
                    "Fried Chicken (Medium Bilao)",
                    "Lumpia (Medium Bilao)",
                    "Sotanghon Guisado (Medium Bilao)"
                ),
                venueInclusions = listOf(
                    "Freshly cooked for Dine-In Event, Pickup, or Delivery ($bCode)"
                ),
                amenities = listOf(
                    "Sealed food-grade bilao platters",
                    "Serving sauces & dips included"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_bilao_3_999",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_trays_5_1799",
                branchId = bId,
                packageName = "5 Medium Trays Set",
                description = "Savory 5 Medium Trays bundle at Lifetime Cafe $bCode with chicken, tuna fillet, lumpia, sotanghon, and curry.",
                price = 1799.0,
                guestCapacity = 20,
                flexibleGuests = true,
                extraGuestPrice = 180.0,
                inclusions = listOf(
                    "Fried Chicken",
                    "Tuna Fillet",
                    "Lumpia",
                    "Sotanghon Guisado",
                    "Chicken Curry"
                ),
                venueInclusions = listOf(
                    "Prepared fresh at Lifetime Cafe $bCode for Event, Pickup, or Delivery"
                ),
                amenities = listOf(
                    "5 Aluminum medium party trays",
                    "Dipping sauces included"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_trays_5_1799",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_trays_6_2199",
                branchId = bId,
                packageName = "6 Medium Trays Set",
                description = "Crowd-favorite 6 Medium Trays catering set with choice of calamares or tuna fillet and double lumpia.",
                price = 2199.0,
                guestCapacity = 25,
                flexibleGuests = true,
                extraGuestPrice = 180.0,
                inclusions = listOf(
                    "Fried Chicken",
                    "Calamares or Tuna Fillet",
                    "2 Trays Lumpia",
                    "Chicken Curry",
                    "Sotanghon Guisado"
                ),
                venueInclusions = listOf(
                    "Available for $bCode Dine-In Events, Pickup, or Delivery"
                ),
                amenities = listOf(
                    "6 Aluminum medium party trays",
                    "Sweet chili & gravy dips"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_trays_6_2199",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_trays_7_2699",
                branchId = bId,
                packageName = "7 Medium Trays Set",
                description = "Complete 7 Medium Trays spread including spaghetti, afritada, curry, tuna fillet, fried chicken, and lumpia.",
                price = 2699.0,
                guestCapacity = 30,
                flexibleGuests = true,
                extraGuestPrice = 180.0,
                inclusions = listOf(
                    "Fried Chicken",
                    "Tuna Fillet",
                    "Chicken Curry",
                    "Sotanghon Guisado",
                    "Chicken Afritada",
                    "Lumpia",
                    "Spaghetti"
                ),
                venueInclusions = listOf(
                    "Prepared fresh at Lifetime Cafe $bCode for Events, Pickup, or Delivery"
                ),
                amenities = listOf(
                    "7 Aluminum medium party trays",
                    "Complimentary dipping sauces"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_trays_7_2699",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_trays_8_2999",
                branchId = bId,
                packageName = "8 Medium Trays Set",
                description = "8 Medium Trays feast at Lifetime Cafe $bCode pairing Filipino pasta favorites with calamares, curry, and afritada.",
                price = 2999.0,
                guestCapacity = 35,
                flexibleGuests = true,
                extraGuestPrice = 180.0,
                inclusions = listOf(
                    "Fried Chicken",
                    "Calamares",
                    "Chicken Curry",
                    "Sotanghon Guisado",
                    "Chicken Afritada",
                    "Lumpia",
                    "Spaghetti",
                    "Macaroni"
                ),
                venueInclusions = listOf(
                    "Available for $bCode Dine-In Events, Pickup, or Delivery"
                ),
                amenities = listOf(
                    "8 Aluminum medium party trays",
                    "Catering-ready sealed lids"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_trays_8_2999",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_trays_10_2999",
                branchId = bId,
                packageName = "10 Medium Trays Classic",
                description = "10 Medium Trays Classic bundle with double fried chicken, double lumpia, double sotanghon, tuna fillet, and pasta.",
                price = 2999.0,
                guestCapacity = 40,
                flexibleGuests = true,
                extraGuestPrice = 180.0,
                inclusions = listOf(
                    "2 Fried Chicken",
                    "Tuna Fillet",
                    "Spaghetti or Macaroni",
                    "2 Lumpia",
                    "2 Sotanghon Guisado",
                    "Chicken Curry",
                    "Chicken Afritada"
                ),
                venueInclusions = listOf(
                    "Prepared fresh at Lifetime Cafe $bCode"
                ),
                amenities = listOf(
                    "10 Aluminum medium party trays",
                    "Complimentary dipping sauces"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_trays_10_2999",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_bilao_6_3499",
                branchId = bId,
                packageName = "6 Medium Bilao Set",
                description = "Festive 6 Medium Bilao platter collection featuring fried chicken, tuna fillet, calamares, lumpia, sotanghon, and curry.",
                price = 3499.0,
                guestCapacity = 30,
                flexibleGuests = true,
                extraGuestPrice = 200.0,
                inclusions = listOf(
                    "Fried Chicken",
                    "Tuna Fillet",
                    "Calamares",
                    "Lumpia",
                    "Sotanghon Guisado",
                    "Chicken Curry"
                ),
                venueInclusions = listOf(
                    "Available for $bCode Dine-In Events, Pickup, or Delivery"
                ),
                amenities = listOf(
                    "6 Medium bilao platters",
                    "Sauces & condiments included"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_bilao_6_3499",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_trays_10_3500",
                branchId = bId,
                packageName = "10 Medium Trays Signature",
                description = "Signature 10 Medium Trays feast featuring chicken buffalo, tuna fillet, curry, afritada, spaghetti, macaroni, and lumpia.",
                price = 3500.0,
                guestCapacity = 40,
                flexibleGuests = true,
                extraGuestPrice = 200.0,
                inclusions = listOf(
                    "Fried Chicken",
                    "Chicken Buffalo",
                    "Chicken Curry",
                    "Chicken Afritada",
                    "Tuna Fillet",
                    "Calamares",
                    "Spaghetti",
                    "Macaroni",
                    "Lumpia",
                    "Sotanghon Guisado"
                ),
                venueInclusions = listOf(
                    "Prepared fresh at Lifetime Cafe $bCode"
                ),
                amenities = listOf(
                    "10 Aluminum medium party trays",
                    "Complete sauce set"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_trays_10_3500",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_letchon_belly_3999",
                branchId = bId,
                packageName = "3 Kls Letchon Belly + 5 Trays",
                description = "Crispy 3 kilos Letchon Belly paired with 5 medium trays of fried chicken, lumpia, chicken curry, spaghetti, and sotanghon.",
                price = 3999.0,
                guestCapacity = 30,
                flexibleGuests = true,
                extraGuestPrice = 220.0,
                inclusions = listOf(
                    "3 Kls Crispy Letchon Belly",
                    "Fried Chicken (Medium Tray)",
                    "Lumpia (Medium Tray)",
                    "Chicken Curry (Medium Tray)",
                    "Spaghetti (Medium Tray)",
                    "Sotanghon Guisado (Medium Tray)"
                ),
                venueInclusions = listOf(
                    "Prepared fresh at Lifetime Cafe $bCode for Event or Pickup"
                ),
                amenities = listOf(
                    "Lechon sauce & vinegar dip included",
                    "5 Aluminum medium party trays"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_letchon_belly_3999",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_bilao_8_4499",
                branchId = bId,
                packageName = "8 Medium Bilao Set",
                description = "Generous 8 Medium Bilao celebration spread with tuna kilaw, calamares, tuna fillet, fried chicken, lumpia, and more.",
                price = 4499.0,
                guestCapacity = 40,
                flexibleGuests = true,
                extraGuestPrice = 200.0,
                inclusions = listOf(
                    "Fried Chicken",
                    "Tuna Fillet",
                    "Calamares",
                    "Lumpia",
                    "Sotanghon Guisado",
                    "Tuna Kilaw",
                    "Chicken Curry",
                    "Chicken Afritada"
                ),
                venueInclusions = listOf(
                    "Available for $bCode Dine-In Events, Pickup, or Delivery"
                ),
                amenities = listOf(
                    "8 Medium bilao platters",
                    "Complete dips & condiments"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_bilao_8_4499",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_xl_trays_5799",
                branchId = bId,
                packageName = "Extra Large Tray Package (50 Pax)",
                description = "Lifetime Cafe & Food Hub Extra Large Tray Package good for 50 people with cordon bleu, buttered chicken, and kakanin.",
                price = 5799.0,
                guestCapacity = 50,
                flexibleGuests = true,
                extraGuestPrice = 220.0,
                inclusions = listOf(
                    "Buttered Chicken (XL Tray)",
                    "Lumpia Shanghai (XL Tray)",
                    "Spaghetti (XL Tray)",
                    "Chicken Cordon Bleu (XL Tray)",
                    "Mixed Kakanin (XL Tray)"
                ),
                venueInclusions = listOf(
                    "Good for 50 pax • Dine-In Event or Catering ($bCode)"
                ),
                amenities = listOf(
                    "5 Extra Large catering aluminum trays",
                    "Cordon bleu & Shanghai dips included"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_xl_trays_5799",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_trays_15_cake_6500",
                branchId = bId,
                packageName = "15 Medium Trays + Customized Cake",
                description = "Birthday & milestone bundle with 15 medium savory trays, mixed fruit, chopsuey, and a customized celebration cake.",
                price = 6500.0,
                guestCapacity = 55,
                flexibleGuests = true,
                extraGuestPrice = 220.0,
                inclusions = listOf(
                    "Customized Celebration Cake",
                    "2 Fried Chicken & Buttered Chicken",
                    "Tuna Kilaw, Chicken Curry & Chicken Afritada",
                    "Sotanghon Guisado, Chopsuey & Mixed Fruit",
                    "2 Lumpia, 2 Spaghetti & 2 Macaroni"
                ),
                venueInclusions = listOf(
                    "Available at Lifetime Cafe $bCode with custom cake dedication"
                ),
                amenities = listOf(
                    "15 Aluminum medium trays + cake box",
                    "Personalized cake greeting"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_trays_15_cake_6500",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_intimate_brew",
                branchId = bId,
                packageName = "$bCode Intimate Celebration",
                description = "Cozy private cafe corner styled for birthdays, christenings, and intimate family milestones at Lifetime Cafe $bCode.",
                price = 6500.0,
                guestCapacity = 20,
                flexibleGuests = true,
                extraGuestPrice = 280.0,
                inclusions = listOf(
                    "20 Specialty Iced or Hot Cafe Beverages",
                    "Artisanal Pasta & Savory Finger Food Platter",
                    "1 Custom Celebration Cake (8-inch)",
                    "Unlimited Flavored Water Station"
                ),
                venueInclusions = listOf(
                    "3-Hour Reserved Cafe Lounge ($bCode)",
                    "Minimalist Floral & Candle Centerpieces",
                    "Dedicated Welcome Signage"
                ),
                amenities = listOf(
                    "Acoustic Sound System & Wireless Mic",
                    "High-Speed Wi-Fi",
                    "2 Dedicated Barista Servers"
                ),
                addOns = listOf(
                    AddOnItem("Extra 1 Hour Venue Extension", 1200.0),
                    AddOnItem("Coffee Cart Barista Service", 2500.0),
                    AddOnItem("Balloon Garland Styling", 1800.0)
                ),
                termsAndConditions = foodTerms,
                imageKey = "event_package",
                isAvailable = true,
                exclusiveSchedule = true
            ),
            EventPackage(
                packageId = "seed_${bId}_food_trays_6_7199",
                branchId = bId,
                packageName = "6 Food Tray Package (50 Pax)",
                description = "Lifetime Cafe & Food Hub 6 XL Food Tray Package good for 50 pax with cordon bleu, chicken bola-bola, and pancit.",
                price = 7199.0,
                guestCapacity = 50,
                flexibleGuests = true,
                extraGuestPrice = 240.0,
                inclusions = listOf(
                    "Pancit Guisado (XL)",
                    "Chicken Bola-bola (XL)",
                    "Tuna Fillet or Calamares (XL)",
                    "Chicken Cordon Bleu (XL)",
                    "Chicken Curry (XL)",
                    "Mixed Kakanin or Empanada (XL)"
                ),
                venueInclusions = listOf(
                    "Good for 50 pax • $bCode Catering, Pickup, or Dine-In Event"
                ),
                amenities = listOf(
                    "6 Large catering aluminum trays",
                    "Sauces & serving dips included"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_food_trays_6_7199",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_bilao_12_8500",
                branchId = bId,
                packageName = "12 Medium Bilao Grand Set",
                description = "12 Medium Bilao banquet bundle with double chicken, tuna fillet, calamares, lumpia, sotanghon, curry, and afritada.",
                price = 8500.0,
                guestCapacity = 60,
                flexibleGuests = true,
                extraGuestPrice = 220.0,
                inclusions = listOf(
                    "2 Fried Chicken Bilao",
                    "2 Tuna Fillet Bilao",
                    "2 Calamares Bilao",
                    "2 Lumpia Bilao",
                    "2 Sotanghon Guisado Bilao",
                    "Chicken Curry & Chicken Afritada Bilao"
                ),
                venueInclusions = listOf(
                    "Prepared fresh at Lifetime Cafe $bCode"
                ),
                amenities = listOf(
                    "12 Medium bilao platters",
                    "Full condiments & sauces"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_bilao_12_8500",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_corporate_brief",
                branchId = bId,
                packageName = "$bCode Executive & Reunion Suite",
                description = "Sunlit private table setting designed for corporate briefings, team offsites, and curated coffee tastings.",
                price = 9800.0,
                guestCapacity = 25,
                flexibleGuests = true,
                extraGuestPrice = 320.0,
                inclusions = listOf(
                    "Specialty Pour-Over & Espresso Carafe Service",
                    "Gourmet Grazing Board & Croissant Sandwiches",
                    "Artisanal Pastries & Fruit Platter"
                ),
                venueInclusions = listOf(
                    "4-Hour Private Boardroom Lounge ($bCode)",
                    "Long Oak Table Setup with Linens"
                ),
                amenities = listOf(
                    "Presentation Display & HDMI",
                    "Dedicated Fiber Wi-Fi",
                    "Whiteboard & Flipchart"
                ),
                addOns = listOf(
                    AddOnItem("Afternoon Merienda Round", 2200.0),
                    AddOnItem("Printed Event Menus", 650.0)
                ),
                termsAndConditions = foodTerms,
                imageKey = "corporate_event",
                isAvailable = true,
                exclusiveSchedule = true
            ),
            EventPackage(
                packageId = "seed_${bId}_xl_letchon_9999",
                branchId = bId,
                packageName = "XL Tray + 8 Kg Letchon Belly (50 Pax)",
                description = "Extra Large Tray Package good for 50 people highlighted by 8 kg crispy Letchon Belly, cordon bleu, pancit, and kakanin.",
                price = 9999.0,
                guestCapacity = 50,
                flexibleGuests = true,
                extraGuestPrice = 250.0,
                inclusions = listOf(
                    "8 Kg Crispy Letchon Belly",
                    "Chicken Bola-bola",
                    "Tuna Fillet or Calamares",
                    "Chicken Cordon Bleu",
                    "Chicken Curry",
                    "Pancit Guisado & Mixed Kakanin or Empanada"
                ),
                venueInclusions = listOf(
                    "Good for 50 pax • $bCode Catering, Pickup, or Event Dining"
                ),
                amenities = listOf(
                    "Carved 8 kg Lechon Belly platter",
                    "Extra large catering trays + sauces"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_xl_letchon_9999",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_letchon_buo_16_14999",
                branchId = bId,
                packageName = "20-25 Kls Letchon Buo + 16 Trays",
                description = "Whole roasted 20–25 kls Letchon Buo feast paired with 16 medium trays including buttered shrimp, tuna kilaw, paklay, and pasta.",
                price = 14999.0,
                guestCapacity = 80,
                flexibleGuests = true,
                extraGuestPrice = 260.0,
                inclusions = listOf(
                    "20-25 Kls Whole Letchon Buo",
                    "2 Fried Chicken, Chicken Curry & Chicken Afritada",
                    "Buttered Shrimp, Tuna Kilaw & Paklay",
                    "2 Lumpia, 2 Spaghetti, 2 Macaroni & Sotanghon Guisado",
                    "Chopsuey & Mixed Fruit"
                ),
                venueInclusions = listOf(
                    "Grand Fiesta Package prepared by Lifetime Cafe $bCode"
                ),
                amenities = listOf(
                    "Whole Letchon Buo + carving tray",
                    "16 Aluminum medium party trays"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_letchon_buo_16_14999",
                isAvailable = true,
                exclusiveSchedule = false
            ),
            EventPackage(
                packageId = "seed_${bId}_grand_pavilion",
                branchId = bId,
                packageName = "$bCode Grand Banquet",
                description = "Full-venue celebration package tailored for weddings, golden anniversaries, and milestone reunions with gourmet dining.",
                price = 18500.0,
                guestCapacity = 50,
                flexibleGuests = true,
                extraGuestPrice = 350.0,
                inclusions = listOf(
                    "Full Buffet Course (3 Mains, Pasta, Salad, Rice)",
                    "50 Handcrafted Espresso & Matcha Drinks",
                    "2-Tier Artisan Celebration Cake",
                    "Pastry & Macaron Dessert Tower"
                ),
                venueInclusions = listOf(
                    "4-Hour Exclusive Full Cafe Access ($bCode)",
                    "Elegant Cream & Gold Table Styling",
                    "VIP Backdrop & Photo Corner"
                ),
                amenities = listOf(
                    "PA Sound System & Projector Screen",
                    "Air-Conditioned Dining Hall",
                    "4 Dedicated Event Coordinators"
                ),
                addOns = listOf(
                    AddOnItem("Grazing Table Upgrade", 3500.0),
                    AddOnItem("Acoustic Duo Live Music", 4500.0),
                    AddOnItem("Souvenir Drip Coffee Bags (50 pcs)", 2500.0)
                ),
                termsAndConditions = foodTerms,
                imageKey = "branch_venue",
                isAvailable = true,
                exclusiveSchedule = true
            ),
            EventPackage(
                packageId = "seed_${bId}_letchon_buo_32_24999",
                branchId = bId,
                packageName = "30-40 Kls Letchon Buo + 32 Trays",
                description = "Ultimate grand event catering package featuring a massive 30–40 kls Whole Letchon Buo and 32 assorted medium trays.",
                price = 24999.0,
                guestCapacity = 150,
                flexibleGuests = true,
                extraGuestPrice = 260.0,
                inclusions = listOf(
                    "30-40 Kls Whole Letchon Buo",
                    "32 Assorted Medium Food Trays",
                    "Chicken, Seafood, Pasta, Noodles, Veggies & Fruit Selection"
                ),
                venueInclusions = listOf(
                    "Grand Wedding & Reunion Catering ($bCode)"
                ),
                amenities = listOf(
                    "Whole Letchon Buo box & sauces",
                    "32 Aluminum medium party trays"
                ),
                addOns = commonFoodAddOns,
                termsAndConditions = foodTerms,
                imageKey = "pkg_letchon_buo_32_24999",
                isAvailable = true,
                exclusiveSchedule = false
            )
        )
    }
}
