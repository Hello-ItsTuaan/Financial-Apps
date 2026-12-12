package com.example.data.model

object DefaultSeedData {

    val supportedCurrencies = listOf("VND", "USD", "EUR", "JPY", "KRW", "SGD", "GBP")

    val defaultExchangeRates: Map<String, Double> = mapOf(
        "VND" to 1.0,
        "USD" to 25_400.0,
        "EUR" to 27_300.0,
        "JPY" to 168.0,
        "KRW" to 18.5,
        "SGD" to 18_950.0,
        "GBP" to 32_100.0
    )

    val defaultWallets = listOf(
        Wallet(
            id = "wallet_cash",
            name = "Ví tiền mặt",
            walletType = WalletType.CASH.name,
            currencyCode = "VND",
            balance = 0.0,
            creditLimit = 0.0,
            colorHex = "#059669",
            iconName = "payments"
        ),
        Wallet(
            id = "wallet_bank",
            name = "Ngân hàng (Lương công ty)",
            walletType = WalletType.BANK.name,
            currencyCode = "VND",
            balance = 0.0,
            creditLimit = 0.0,
            colorHex = "#0284C7",
            iconName = "account_balance"
        ),
        Wallet(
            id = "wallet_ewallet",
            name = "Ví điện tử",
            walletType = WalletType.EWALLET.name,
            currencyCode = "VND",
            balance = 0.0,
            creditLimit = 0.0,
            colorHex = "#7C3AED",
            iconName = "smartphone"
        ),
        Wallet(
            id = "wallet_savings",
            name = "Quỹ tiết kiệm",
            walletType = WalletType.SAVINGS.name,
            currencyCode = "VND",
            balance = 0.0,
            creditLimit = 0.0,
            colorHex = "#0D9488",
            iconName = "savings"
        )
    )

    data class MoneySourcePreset(
        val id: String,
        val label: String,
        val walletType: WalletType,
        val isIncomeSource: Boolean,
        val categoryId: String
    )

    val onboardingSourcePresets = listOf(
        MoneySourcePreset("src_salary", "Lương công ty", WalletType.BANK, true, "cat_salary"),
        MoneySourcePreset("src_side", "Làm thêm / Kinh doanh", WalletType.EWALLET, true, "cat_side_income"),
        MoneySourcePreset("src_cash", "Tiền mặt đang giữ", WalletType.CASH, false, "cat_other_income"),
        MoneySourcePreset("src_savings", "Tiền tiết kiệm / Lương hưu", WalletType.SAVINGS, true, "cat_other_income")
    )

    val defaultCategories = listOf(
        Category(
            id = "cat_food",
            name = "Ăn uống",
            txType = TxType.EXPENSE.name,
            ruleGroup = RuleGroup.NEEDS.name,
            fixedCost = false,
            subcategories = listOf("Cơm trưa", "Cà phê & Trà", "Đi chợ / Siêu thị", "Ăn tối & Tiệc"),
            colorHex = "#059669",
            iconName = "restaurant"
        ),
        Category(
            id = "cat_housing",
            name = "Nhà cửa & Tiện ích",
            txType = TxType.EXPENSE.name,
            ruleGroup = RuleGroup.NEEDS.name,
            fixedCost = true,
            subcategories = listOf("Tiền thuê nhà", "Điện & Nước", "Internet & Wi-Fi", "Phí quản lý"),
            colorHex = "#0284C7",
            iconName = "home"
        ),
        Category(
            id = "cat_transport",
            name = "Di chuyển",
            txType = TxType.EXPENSE.name,
            ruleGroup = RuleGroup.NEEDS.name,
            fixedCost = false,
            subcategories = listOf("Xăng xe", "Grab / Taxi", "Gửi xe & Cầu đường", "Bảo dưỡng xe"),
            colorHex = "#0D9488",
            iconName = "directions_car"
        ),
        Category(
            id = "cat_shopping",
            name = "Mua sắm",
            txType = TxType.EXPENSE.name,
            ruleGroup = RuleGroup.WANTS.name,
            fixedCost = false,
            subcategories = listOf("Quần áo & Giày dép", "Đồ gia dụng", "Mỹ phẩm", "Phụ kiện công nghệ"),
            colorHex = "#D97706",
            iconName = "shopping_bag"
        ),
        Category(
            id = "cat_entertainment",
            name = "Giải trí & Thư giãn",
            txType = TxType.EXPENSE.name,
            ruleGroup = RuleGroup.WANTS.name,
            fixedCost = false,
            subcategories = listOf("Xem phim", "Netflix / Spotify", "Sở thích", "Gặp gỡ bạn bè"),
            colorHex = "#7C3AED",
            iconName = "sports_esports"
        ),
        Category(
            id = "cat_health",
            name = "Sức khỏe & Thể thao",
            txType = TxType.EXPENSE.name,
            ruleGroup = RuleGroup.NEEDS.name,
            fixedCost = false,
            subcategories = listOf("Khám bệnh & Thuốc", "Gym & Yoga", "Bảo hiểm y tế"),
            colorHex = "#EF4444",
            iconName = "favorite"
        ),
        Category(
            id = "cat_education",
            name = "Giáo dục & Phát triển",
            txType = TxType.EXPENSE.name,
            ruleGroup = RuleGroup.WANTS.name,
            fixedCost = true,
            subcategories = listOf("Khóa học", "Sách & Tài liệu", "Chứng chỉ"),
            colorHex = "#2563EB",
            iconName = "school"
        ),
        Category(
            id = "cat_family",
            name = "Gia đình & Hiếu hỉ",
            txType = TxType.EXPENSE.name,
            ruleGroup = RuleGroup.WANTS.name,
            fixedCost = false,
            subcategories = listOf("Biếu bố mẹ", "Quà tặng", "Tiệc cưới / Thăm hỏi"),
            colorHex = "#EC4899",
            iconName = "volunteer_activism"
        ),
        Category(
            id = "cat_travel",
            name = "Du lịch & Nghỉ dưỡng",
            txType = TxType.EXPENSE.name,
            ruleGroup = RuleGroup.WANTS.name,
            fixedCost = false,
            subcategories = listOf("Vé máy bay / Tàu", "Khách sạn", "Ăn chơi địa phương"),
            colorHex = "#06B6D4",
            iconName = "flight"
        ),
        Category(
            id = "cat_invest",
            name = "Đầu tư & Tiết kiệm",
            txType = TxType.EXPENSE.name,
            ruleGroup = RuleGroup.SAVINGS.name,
            fixedCost = true,
            subcategories = listOf("Gửi tiết kiệm", "Chứng khoán / Quỹ mở", "Vàng / Ngoại tệ"),
            colorHex = "#10B981",
            iconName = "trending_up"
        ),
        Category(
            id = "cat_debt_pay",
            name = "Trả nợ & Trả góp",
            txType = TxType.EXPENSE.name,
            ruleGroup = RuleGroup.NEEDS.name,
            fixedCost = true,
            subcategories = listOf("Thanh toán thẻ tín dụng", "Trả góp hàng tháng"),
            colorHex = "#64748B",
            iconName = "receipt_long"
        ),
        Category(
            id = "cat_salary",
            name = "Lương & Thưởng",
            txType = TxType.INCOME.name,
            ruleGroup = RuleGroup.INCOME.name,
            fixedCost = true,
            subcategories = listOf("Lương chính", "Thưởng KPI", "Phụ cấp"),
            colorHex = "#059669",
            iconName = "work"
        ),
        Category(
            id = "cat_side_income",
            name = "Kinh doanh & Freelance",
            txType = TxType.INCOME.name,
            ruleGroup = RuleGroup.INCOME.name,
            fixedCost = false,
            subcategories = listOf("Dự án ngoài", "Bán hàng online", "Hoa hồng"),
            colorHex = "#0D9488",
            iconName = "storefront"
        ),
        Category(
            id = "cat_other_income",
            name = "Lãi & Thu nhập khác",
            txType = TxType.INCOME.name,
            ruleGroup = RuleGroup.INCOME.name,
            fixedCost = false,
            subcategories = listOf("Lãi ngân hàng", "Cổ tức", "Hoàn tiền / Quà tặng"),
            colorHex = "#14B8A6",
            iconName = "attach_money"
        )
    )

    val defaultTemplates = listOf(
        QuickTemplate(
            id = "tpl_coffee",
            title = "Cà phê sáng",
            txType = TxType.EXPENSE.name,
            amountInVnd = 35_000.0,
            walletId = "wallet_cash",
            categoryId = "cat_food",
            subcategory = "Cà phê & Trà"
        ),
        QuickTemplate(
            id = "tpl_lunch",
            title = "Cơm trưa",
            txType = TxType.EXPENSE.name,
            amountInVnd = 55_000.0,
            walletId = "wallet_ewallet",
            categoryId = "cat_food",
            subcategory = "Cơm trưa"
        ),
        QuickTemplate(
            id = "tpl_fuel",
            title = "Đổ xăng",
            txType = TxType.EXPENSE.name,
            amountInVnd = 80_000.0,
            walletId = "wallet_cash",
            categoryId = "cat_transport",
            subcategory = "Xăng xe"
        )
    )
}
