/**
 * The preset chart of accounts, based on the Philippine UACS / COA Revised Chart of Accounts (RCA).
 * Codes are the 8-digit RCA object codes (the first digit tells the group:
 * 1 = Asset, 2 = Liability, 3 = Equity, 4 = Income, 5 = Expense).
 *
 * This is a working selection of the most common accounts, not the full UACS list
 * (the full list has hundreds of accounts). To add one, add a line here -
 * it is loaded into the database automatically the next time the app starts.
 */
public class Chart {

    // { code, account title, type, normal balance }
    public static final String[][] ACCOUNTS = {
        // ---- ASSETS ----
        {"10101010", "Cash-Collecting Officers",                    "ASSET", "DEBIT"},
        {"10101020", "Petty Cash",                                  "ASSET", "DEBIT"},
        {"10104010", "Cash-Treasury/Agency Deposit, Regular",       "ASSET", "DEBIT"},
        {"10104040", "Cash-Modified Disbursement System (MDS), Regular", "ASSET", "DEBIT"},
        {"10301010", "Accounts Receivable",                         "ASSET", "DEBIT"},
        {"10301050", "Interests Receivable",                        "ASSET", "DEBIT"},
        {"10305020", "Due from Officers and Employees",             "ASSET", "DEBIT"},
        {"10404010", "Office Supplies Inventory",                   "ASSET", "DEBIT"},
        {"10605020", "Office Equipment",                            "ASSET", "DEBIT"},
        {"10605021", "Accumulated Depreciation-Office Equipment",   "ASSET", "CREDIT"}, // contra-asset
        {"19901040", "Advances to Officers and Employees",          "ASSET", "DEBIT"},
        {"19902020", "Prepaid Rent",                                "ASSET", "DEBIT"},
        {"19902050", "Prepaid Insurance",                           "ASSET", "DEBIT"},

        // ---- LIABILITIES ----
        {"20101010", "Accounts Payable",                            "LIABILITY", "CREDIT"},
        {"20201010", "Due to BIR",                                  "LIABILITY", "CREDIT"},

        // ---- EQUITY ----
        {"30101010", "Accumulated Surplus/(Deficit)",               "EQUITY", "CREDIT"},
        {"30101030", "Contributed Capital",                         "EQUITY", "CREDIT"},

        // ---- INCOME ----
        {"40201010", "Permit Fees",                                 "INCOME", "CREDIT"},
        {"40201020", "Registration Fees",                           "INCOME", "CREDIT"},
        {"40201040", "Clearance and Certification Fees",            "INCOME", "CREDIT"},
        {"40201060", "Licensing Fees",                              "INCOME", "CREDIT"},
        {"40201130", "Processing Fees",                             "INCOME", "CREDIT"},
        {"40201140", "Fines and Penalties-Service Income",          "INCOME", "CREDIT"},
        {"40202210", "Interest Income",                             "INCOME", "CREDIT"},
        {"40699990", "Miscellaneous Income",                        "INCOME", "CREDIT"},

        // ---- EXPENSES ----
        {"50101010", "Salaries and Wages-Regular",                  "EXPENSE", "DEBIT"},
        {"50102010", "Personal Economic Relief Allowance (PERA)",   "EXPENSE", "DEBIT"},
        {"50201010", "Traveling Expenses-Local",                    "EXPENSE", "DEBIT"},
        {"50202010", "Training Expenses",                           "EXPENSE", "DEBIT"},
        {"50203010", "Office Supplies Expenses",                    "EXPENSE", "DEBIT"},
        {"50203050", "Food Supplies Expenses",                      "EXPENSE", "DEBIT"},
        {"50204010", "Water Expenses",                              "EXPENSE", "DEBIT"},
        {"50204020", "Electricity Expenses",                        "EXPENSE", "DEBIT"},
        {"50205010", "Postage and Courier Services",                "EXPENSE", "DEBIT"},
        {"50205020", "Telephone Expenses",                          "EXPENSE", "DEBIT"},
        {"50205030", "Internet Subscription Expenses",              "EXPENSE", "DEBIT"},
        {"50211010", "Legal Services",                              "EXPENSE", "DEBIT"},
        {"50212020", "Janitorial Services",                         "EXPENSE", "DEBIT"},
        {"50215010", "Taxes, Duties and Licenses",                  "EXPENSE", "DEBIT"},
        {"50215030", "Insurance Expenses",                          "EXPENSE", "DEBIT"},
        {"50299050", "Rent/Lease Expenses",                         "EXPENSE", "DEBIT"},
        {"50501050", "Depreciation-Machinery and Equipment",        "EXPENSE", "DEBIT"},
    };
}
