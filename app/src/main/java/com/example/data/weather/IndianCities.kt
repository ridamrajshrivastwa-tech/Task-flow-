package com.example.data.weather

data class IndianCity(
    val name: String,
    val state: String,
    val lat: Double,
    val lon: Double,
    val region: String = "Central",
    val isUnionTerritory: Boolean = false
)

object IndianCities {
    val regions = listOf("All", "North", "South", "East", "West", "Central", "Northeast", "UTs")

    /**
     * Covers ALL 28 Indian States and ALL 8 Union Territories (36 capitals/hubs)
     * plus major metro cities for live Open-Meteo weather forecasts.
     */
    val list = listOf(
        // --- 28 Indian States ---
        IndianCity("Visakhapatnam", "Andhra Pradesh", 17.6868, 83.2185, "South"),
        IndianCity("Amaravati", "Andhra Pradesh", 16.5062, 80.6480, "South"),
        IndianCity("Itanagar", "Arunachal Pradesh", 27.0844, 93.6053, "Northeast"),
        IndianCity("Guwahati", "Assam", 26.1445, 91.7362, "Northeast"),
        IndianCity("Dispur", "Assam", 26.1433, 91.7898, "Northeast"),
        IndianCity("Patna", "Bihar", 25.5941, 85.1376, "East"),
        IndianCity("Raipur", "Chhattisgarh", 21.2514, 81.6296, "Central"),
        IndianCity("Panaji", "Goa", 15.4909, 73.8278, "West"),
        IndianCity("Gandhinagar", "Gujarat", 23.2156, 72.6369, "West"),
        IndianCity("Ahmedabad", "Gujarat", 23.0225, 72.5714, "West"),
        IndianCity("Surat", "Gujarat", 21.1702, 72.8311, "West"),
        IndianCity("Gurugram", "Haryana", 28.4595, 77.0266, "North"),
        IndianCity("Shimla", "Himachal Pradesh", 31.1048, 77.1734, "North"),
        IndianCity("Ranchi", "Jharkhand", 23.3441, 85.3096, "East"),
        IndianCity("Bengaluru", "Karnataka", 12.9716, 77.5946, "South"),
        IndianCity("Mysuru", "Karnataka", 12.2958, 76.6394, "South"),
        IndianCity("Thiruvananthapuram", "Kerala", 8.5241, 76.9366, "South"),
        IndianCity("Kochi", "Kerala", 9.9312, 76.2673, "South"),
        IndianCity("Bhopal", "Madhya Pradesh", 23.2599, 77.4126, "Central"),
        IndianCity("Indore", "Madhya Pradesh", 22.7196, 75.8577, "Central"),
        IndianCity("Mumbai", "Maharashtra", 19.0760, 72.8777, "West"),
        IndianCity("Pune", "Maharashtra", 18.5204, 73.8567, "West"),
        IndianCity("Nagpur", "Maharashtra", 21.1458, 79.0882, "West"),
        IndianCity("Imphal", "Manipur", 24.8170, 93.9368, "Northeast"),
        IndianCity("Shillong", "Meghalaya", 25.5788, 91.8933, "Northeast"),
        IndianCity("Aizawl", "Mizoram", 23.7271, 92.7176, "Northeast"),
        IndianCity("Kohima", "Nagaland", 25.6751, 94.1086, "Northeast"),
        IndianCity("Bhubaneswar", "Odisha", 20.2961, 85.8245, "East"),
        IndianCity("Amritsar", "Punjab", 31.6340, 74.8723, "North"),
        IndianCity("Ludhiana", "Punjab", 30.9010, 75.8573, "North"),
        IndianCity("Jaipur", "Rajasthan", 26.9124, 75.7873, "North"),
        IndianCity("Udaipur", "Rajasthan", 24.5854, 73.7125, "North"),
        IndianCity("Gangtok", "Sikkim", 27.3389, 88.6065, "Northeast"),
        IndianCity("Chennai", "Tamil Nadu", 13.0827, 80.2707, "South"),
        IndianCity("Coimbatore", "Tamil Nadu", 11.0168, 76.9558, "South"),
        IndianCity("Hyderabad", "Telangana", 17.3850, 78.4867, "South"),
        IndianCity("Agartala", "Tripura", 23.8315, 91.2868, "Northeast"),
        IndianCity("Lucknow", "Uttar Pradesh", 26.8467, 80.9462, "North"),
        IndianCity("Varanasi", "Uttar Pradesh", 25.3176, 82.9739, "North"),
        IndianCity("Noida", "Uttar Pradesh", 28.5355, 77.3910, "North"),
        IndianCity("Dehradun", "Uttarakhand", 30.3165, 78.0322, "North"),
        IndianCity("Kolkata", "West Bengal", 22.5726, 88.3639, "East"),
        IndianCity("Siliguri", "West Bengal", 26.7271, 88.3953, "East"),

        // --- 8 Union Territories ---
        IndianCity("Sri Vijaya Puram", "Andaman & Nicobar Islands", 11.6234, 92.7265, "UTs", true),
        IndianCity("Chandigarh", "Chandigarh", 30.7333, 76.7794, "UTs", true),
        IndianCity("Daman", "Dadra & Nagar Haveli and Daman & Diu", 20.3974, 72.8328, "UTs", true),
        IndianCity("New Delhi", "Delhi (NCT)", 28.6139, 77.2090, "UTs", true),
        IndianCity("Srinagar", "Jammu & Kashmir", 34.0837, 74.7973, "UTs", true),
        IndianCity("Jammu", "Jammu & Kashmir", 32.7266, 74.8570, "UTs", true),
        IndianCity("Leh", "Ladakh", 34.1526, 77.5771, "UTs", true),
        IndianCity("Kavaratti", "Lakshadweep", 10.5593, 72.6358, "UTs", true),
        IndianCity("Puducherry", "Puducherry", 11.9416, 79.8083, "UTs", true)
    )

    fun findByName(name: String): IndianCity =
        list.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: list.firstOrNull { it.state.equals(name, ignoreCase = true) }
            ?: list.first { it.name == "Mumbai" }

    fun stateAndUtCount(): Int = list.map { it.state }.distinct().size
}

data class WorldCityOption(
    val city: String,
    val country: String,
    val timeZoneId: String
)

object WorldCityCatalog {
    val cities = listOf(
        WorldCityOption("New Delhi", "India", "Asia/Kolkata"),
        WorldCityOption("Mumbai", "India", "Asia/Kolkata"),
        WorldCityOption("Bengaluru", "India", "Asia/Kolkata"),
        WorldCityOption("Kolkata", "India", "Asia/Kolkata"),
        WorldCityOption("Dubai", "UAE", "Asia/Dubai"),
        WorldCityOption("Singapore", "Singapore", "Asia/Singapore"),
        WorldCityOption("Tokyo", "Japan", "Asia/Tokyo"),
        WorldCityOption("Seoul", "South Korea", "Asia/Seoul"),
        WorldCityOption("Bangkok", "Thailand", "Asia/Bangkok"),
        WorldCityOption("Sydney", "Australia", "Australia/Sydney"),
        WorldCityOption("Auckland", "New Zealand", "Pacific/Auckland"),
        WorldCityOption("London", "United Kingdom", "Europe/London"),
        WorldCityOption("Paris", "France", "Europe/Paris"),
        WorldCityOption("Berlin", "Germany", "Europe/Berlin"),
        WorldCityOption("Zurich", "Switzerland", "Europe/Zurich"),
        WorldCityOption("Cairo", "Egypt", "Africa/Cairo"),
        WorldCityOption("Nairobi", "Kenya", "Africa/Nairobi"),
        WorldCityOption("New York", "United States", "America/New_York"),
        WorldCityOption("Chicago", "United States", "America/Chicago"),
        WorldCityOption("Los Angeles", "United States", "America/Los_Angeles"),
        WorldCityOption("Toronto", "Canada", "America/Toronto"),
        WorldCityOption("São Paulo", "Brazil", "America/Sao_Paulo"),
        WorldCityOption("San Francisco", "United States", "America/Los_Angeles"),
        WorldCityOption("Hong Kong", "China", "Asia/Hong_Kong"),
        WorldCityOption("Riyadh", "Saudi Arabia", "Asia/Riyadh")
    )
}
