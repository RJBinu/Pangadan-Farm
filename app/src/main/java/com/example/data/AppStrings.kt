package com.example.data

import androidx.compose.runtime.Immutable

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "EN"),
    MALAYALAM("ml", "മല")
}

@Immutable
interface FarmStrings {
    val appName: String
    val tagline: String
    val signInWithGoogle: String
    val signOut: String
    val ownerRole: String
    val managerRole: String
    val setupWorkspaceTitle: String
    val setupWorkspaceSubtitle: String
    val createFarmButton: String
    val joinInvitedFarmTitle: String
    val joinFarmButton: String
    val farmNameLabel: String
    val defaultLangLabel: String
    val loading: String
    val save: String
    val cancel: String
    val delete: String
    val edit: String
    val close: String
    val add: String
    val confirmDeleteTitle: String
    val confirmDeleteBody: String
    val search: String
    val all: String
    val notes: String
    val date: String
    val today: String
    val retry: String
    val ownerOnlyNotice: String
    val savedSuccess: String
    val deletedSuccess: String
    val requiredFieldError: String
    val invalidNumberError: String
    val errorPrefix: String

    // Navigation Tabs
    val navHome: String
    val navFarm: String
    val navTeam: String
    val navFleet: String
    val navBooks: String

    // Home Dashboard
    val greetingMorning: String
    val netProfitThisMonth: String
    val salesIncome: String
    val totalExpenses: String
    val stockBunches: String
    val workersPresent: String
    val fleetAlerts: String
    val lowStockAlerts: String
    val quickActions: String
    val weeklyOverview: String
    val addSale: String
    val addExpense: String
    val markAttendance: String
    val logFuel: String
    val logHarvest: String
    val addPlot: String
    val noAlertsTitle: String
    val noAlertsBody: String

    // Farm (Plots & Inventory)
    val tabPlots: String
    val tabInventory: String
    val emptyPlotsTitle: String
    val emptyPlotsBody: String
    val plotName: String
    val bananaVariety: String
    val areaAcres: String
    val plantedDate: String
    val expectedHarvest: String
    val growthStage: String
    val bunchCount: String
    val recordHarvest: String
    val harvestQty: String
    val stagePlanting: String
    val stageGrowing: String
    val stageFlowering: String
    val stageReady: String
    val stageHarvested: String
    val emptyInventoryTitle: String
    val emptyInventoryBody: String
    val itemName: String
    val itemCategory: String
    val catHarvest: String
    val catInput: String
    val unitLabel: String
    val unitBunches: String
    val unitKg: String
    val unitBags: String
    val unitLiters: String
    val unitPieces: String
    val currentStock: String
    val lowStockAt: String
    val avgUnitCost: String
    val adjustStock: String
    val stockIn: String
    val stockOut: String
    val spoilage: String
    val lowStockBadge: String
    val movementHistory: String
    val linkInventoryItem: String
    val noneOption: String
    val quantity: String
    val reason: String

    // Team (Workers, Attendance, Payroll)
    val tabWorkers: String
    val tabAttendance: String
    val tabPayroll: String
    val emptyWorkersTitle: String
    val emptyWorkersBody: String
    val addWorker: String
    val workerName: String
    val phone: String
    val roleSpecialty: String
    val dailyWage: String
    val activeWorker: String
    val markAllPresent: String
    val present: String
    val halfDay: String
    val absent: String
    val onLeave: String
    val dailyTask: String
    val overtimeHours: String
    val advancePaid: String
    val payrollRun: String
    val createPayrollRun: String
    val emptyPayrollTitle: String
    val emptyPayrollBody: String
    val periodLabel: String
    val startDate: String
    val endDate: String
    val grossWages: String
    val overtimeTotal: String
    val advancesTotal: String
    val netPayable: String
    val statusDraft: String
    val statusApproved: String
    val approveAndPost: String
    val calculateFromAttendance: String
    val payrollBreakdown: String

    // Fleet (Pickups)
    val tabVehicles: String
    val tabFleetLogs: String
    val addVehicle: String
    val emptyFleetTitle: String
    val emptyFleetBody: String
    val vehicleName: String
    val plateNumber: String
    val odometerKm: String
    val nextServiceKm: String
    val nextServiceDate: String
    val insuranceDue: String
    val fitnessDue: String
    val fuelType: String
    val fuelEfficiency: String
    val serviceDueBadge: String
    val logTypeFuel: String
    val logTypeMaintenance: String
    val logTypeRoute: String
    val fuelLiters: String
    val costAmount: String
    val distanceKm: String
    val origin: String
    val destination: String
    val driverName: String
    val loadSummary: String
    val serviceTitle: String
    val emptyLogsTitle: String
    val emptyLogsBody: String

    // Books (Ledger, Reports, Audit, Settings)
    val tabLedger: String
    val tabReports: String
    val tabAudit: String
    val tabAccess: String
    val entrySale: String
    val entryPurchase: String
    val entryExpense: String
    val category: String
    val partyBuyerVendor: String
    val subtotal: String
    val taxAmount: String
    val totalAmount: String
    val paymentStatus: String
    val statusPaid: String
    val statusCredit: String
    val emptyLedgerTitle: String
    val emptyLedgerBody: String
    val periodWeekly: String
    val periodMonthly: String
    val periodYearly: String
    val profitAndLoss: String
    val revenueLabel: String
    val purchasesLabel: String
    val expensesLabel: String
    val payrollCostLabel: String
    val fuelMaintLabel: String
    val netProfitLabel: String
    val taxSummaryTitle: String
    val outputTax: String
    val inputTax: String
    val netTaxLabel: String
    val taxNote: String
    val inventorySummaryTitle: String
    val stockUnitsIn: String
    val stockUnitsOut: String
    val emptyAuditTitle: String
    val emptyAuditBody: String
    val auditModuleAll: String
    val teamAccessTitle: String
    val addManagerEmail: String
    val managerEmailHint: String
    val invitedManagers: String
    val noManagersYet: String
    val settingsTitle: String
    val signedInAs: String
    val currencyLabel: String
    val useLocalAccount: String
    val localAccountTitle: String
    val createLocalTab: String
    val signInLocalTab: String
    val fullNameLabel: String
    val usernameLabel: String
    val passwordPinLabel: String
    val createLocalButton: String
    val signInLocalButton: String
    val localModeBadge: String
    val localModeNotice: String
    val addLocalManager: String
    val localManagersTitle: String
    val noLocalManagersYet: String
    val orDivider: String
    val recordAdvance: String
    val wageAdvanceTitle: String
    val advanceAmountLabel: String
    val addToExistingAdvance: String
    val replaceAdvance: String
    val existingAdvanceOnDate: String
    val newAdvanceTotal: String
    val weeklyAdvancesTitle: String
    val weeklyPayrollImpact: String
    val noWageUntilPresent: String
    val outsideWeekRangeHint: String
    val selectWorkerLabel: String
    val advanceShortBadge: String
    val addPurchase: String
    val purchaseAreaLabel: String
    val subCategoryLabel: String
    val areaFarming: String
    val areaVehicle: String
    val areaGeneral: String
    val itemBoughtLabel: String
    val forVehicleOptional: String
    val forPlotOptional: String
    val shopVendorLabel: String
    val overtimeDialogTitle: String
    val addOvertimeAction: String
    val overtimeWageLabel: String
    val workerOtRateHint: String
    val effectiveOtRateLabel: String
    val autoRateTag: String
    val customRateTag: String
    val shiftHoursLabel: String
    val defaultDailyWageLabel: String
    val defaultLowStockLabel: String
    val serviceAlertKmLabel: String
    val defaultTaxPercentLabel: String
    val wagesOvertimeSection: String
    val alertsDefaultsSection: String
    val otPayPreviewLabel: String
    val manageTeamAccess: String
    val openSettingsLabel: String
    val applyTaxLabel: String
    val auditSummaryTab: String
    val auditLogTab: String
    val auditAllTime: String
    val auditSectionOverview: String
    val auditSectionSales: String
    val auditSectionPurchases: String
    val auditSectionStock: String
    val auditSectionWorkers: String
    val auditSalesSummary: String
    val auditPurchaseSummary: String
    val auditStockSummary: String
    val auditWorkersSummary: String
    val auditEntriesCount: String
    val auditTopBuyers: String
    val auditTopVendors: String
    val auditPaidLabel: String
    val auditCreditLabel: String
    val auditTaxCollected: String
    val auditInputTax: String
    val auditStockValue: String
    val auditLowStockItems: String
    val auditDaysWorked: String
    val auditBaseSalary: String
    val auditLeavesLabel: String
    val auditAbsentLabel: String
    val auditHalfDayLabel: String
    val auditNetSalary: String
    val auditTotalPayroll: String
    val auditNoWorkersData: String
    val auditNoSalesData: String
    val auditNoPurchasesData: String
    val auditNoStockData: String
    val auditTapForDetails: String
    val creditDuesFilter: String
    val creditDuesTitle: String
    val toCollectLabel: String
    val toPayLabel: String
    val markPaidAction: String
    val settleCreditTitle: String
    val settledDateLabel: String
    val settlementNoteLabel: String
    val settledOnPrefix: String
    val pendingBillsCount: String
    val selectDateTitle: String
    val clearDateAction: String
    val sharePdfAction: String
    val shareWhatsappAction: String
    val shareReportTitle: String
    val shareFailedMsg: String
    val recordPaymentAction: String
    val recordPaymentTitle: String
    val partialPaymentLabel: String
    val fullBalanceLabel: String
    val paymentAmountLabel: String
    val remainingDueLabel: String
    val paidSoFarLabel: String
    val paymentHistoryTitle: String
    val partyBalancesTitle: String
    val partiallyPaidBadge: String
    val billsCountSuffix: String
    val invalidAmountError: String
    val fromDateLabel: String
    val toDateLabel: String
    val clearFiltersAction: String
    val dateRangeLast7Days: String
    val dateRangeLast30Days: String
    val filterDateLabel: String
    val matchedCountPrefix: String
    val lowStockFilter: String
    val unmarkedLabel: String
    val workerDetailsTitle: String
    val attendanceHistoryTitle: String
    val noAttendanceHistory: String
    val viewHistoryAction: String
    val allTimeLabel: String
    val activeStatusBadge: String
    val inactiveStatusBadge: String
    val postToExpensesLabel: String
    val backupRestoreTitle: String
    val backupRestoreDesc: String
    val exportBackupAction: String
    val restoreBackupAction: String
    val restoreConfirmTitle: String
    val restoreConfirmBody: String
    val backupExportedMsg: String
    val backupRestoredMsg: String
    val backupFailedMsg: String
}

private object EnglishStrings : FarmStrings {
    override val appName = "Pangadan Farm"
    override val tagline = "Banana farm operations, fleet, payroll & accounts"
    override val signInWithGoogle = "Sign in with Google"
    override val signOut = "Sign out"
    override val ownerRole = "Owner"
    override val managerRole = "Manager"
    override val setupWorkspaceTitle = "Welcome to Pangadan Farm"
    override val setupWorkspaceSubtitle = "Create your clean farm workspace as Owner, or join a farm your Owner invited you to."
    override val createFarmButton = "Create Farm Workspace"
    override val joinInvitedFarmTitle = "You are invited as Manager"
    override val joinFarmButton = "Join Workspace"
    override val farmNameLabel = "Farm Name"
    override val defaultLangLabel = "Default Language"
    override val loading = "Loading…"
    override val save = "Save"
    override val cancel = "Cancel"
    override val delete = "Delete"
    override val edit = "Edit"
    override val close = "Close"
    override val add = "Add"
    override val confirmDeleteTitle = "Delete record?"
    override val confirmDeleteBody = "This action removes the record and is permanently logged in the audit trail."
    override val search = "Search"
    override val all = "All"
    override val notes = "Notes"
    override val date = "Date"
    override val today = "Today"
    override val retry = "Retry"
    override val ownerOnlyNotice = "Owner permission required"
    override val savedSuccess = "Saved successfully"
    override val deletedSuccess = "Deleted and logged in audit trail"
    override val requiredFieldError = "Please fill in all required fields"
    override val invalidNumberError = "Please enter valid non-negative numbers"
    override val errorPrefix = "Error"

    override val navHome = "Home"
    override val navFarm = "Farm"
    override val navTeam = "Team"
    override val navFleet = "Fleet"
    override val navBooks = "Books"

    override val greetingMorning = "Farm Pulse"
    override val netProfitThisMonth = "Net Profit (This Month)"
    override val salesIncome = "Sales"
    override val totalExpenses = "Expenses"
    override val stockBunches = "Harvest Stock"
    override val workersPresent = "Present Today"
    override val fleetAlerts = "Service Alerts"
    override val lowStockAlerts = "Low Stock"
    override val quickActions = "Quick Actions"
    override val weeklyOverview = "Weekly Sales vs Outflow"
    override val addSale = "New Sale"
    override val addExpense = "Expense"
    override val markAttendance = "Attendance"
    override val logFuel = "Log Fuel"
    override val logHarvest = "Harvest"
    override val addPlot = "Add Plot"
    override val noAlertsTitle = "All clear today"
    override val noAlertsBody = "No low-stock items or overdue pickup services."

    override val tabPlots = "Plots"
    override val tabInventory = "Inventory"
    override val emptyPlotsTitle = "No banana plots yet"
    override val emptyPlotsBody = "Add your first Nendran, Poovan, or Robusta plot to track growth and harvests."
    override val plotName = "Plot / Block Name"
    override val bananaVariety = "Banana Variety"
    override val areaAcres = "Area (Acres)"
    override val plantedDate = "Planted Date"
    override val expectedHarvest = "Expected Harvest Date"
    override val growthStage = "Growth Stage"
    override val bunchCount = "Bunch Count"
    override val recordHarvest = "Record Harvest"
    override val harvestQty = "Harvested Qty"
    override val stagePlanting = "Planting"
    override val stageGrowing = "Growing"
    override val stageFlowering = "Flowering"
    override val stageReady = "Ready"
    override val stageHarvested = "Harvested"
    override val emptyInventoryTitle = "Inventory is empty"
    override val emptyInventoryBody = "Track harvested banana bunches, kg, fertilizers, and farm supplies daily."
    override val itemName = "Item Name"
    override val itemCategory = "Category"
    override val catHarvest = "Harvest"
    override val catInput = "Farm Input"
    override val unitLabel = "Unit"
    override val unitBunches = "Bunches"
    override val unitKg = "Kg"
    override val unitBags = "Bags"
    override val unitLiters = "Liters"
    override val unitPieces = "Pieces"
    override val currentStock = "Current Stock"
    override val lowStockAt = "Low Stock Alert At"
    override val avgUnitCost = "Avg Unit Cost (₹)"
    override val adjustStock = "Adjust Stock"
    override val stockIn = "Stock In"
    override val stockOut = "Stock Out"
    override val spoilage = "Spoilage"
    override val lowStockBadge = "Low Stock"
    override val movementHistory = "Movement History"
    override val linkInventoryItem = "Link Inventory Item (optional)"
    override val noneOption = "None"
    override val quantity = "Quantity"
    override val reason = "Reason / Remarks"

    override val tabWorkers = "Workers"
    override val tabAttendance = "Attendance"
    override val tabPayroll = "Payroll"
    override val emptyWorkersTitle = "No workers added"
    override val emptyWorkersBody = "Add your 10+ farm workers with daily wage rates to track tasks, attendance, and payroll."
    override val addWorker = "Add Worker"
    override val workerName = "Worker Name"
    override val phone = "Phone Number"
    override val roleSpecialty = "Role / Specialty"
    override val dailyWage = "Daily Wage (₹)"
    override val activeWorker = "Active"
    override val markAllPresent = "Mark All Present"
    override val present = "Present"
    override val halfDay = "Half"
    override val absent = "Absent"
    override val onLeave = "Leave"
    override val dailyTask = "Assigned Task"
    override val overtimeHours = "Overtime (hrs)"
    override val advancePaid = "Advance Paid (₹)"
    override val payrollRun = "Payroll Run"
    override val createPayrollRun = "New Payroll Run"
    override val emptyPayrollTitle = "No payroll runs yet"
    override val emptyPayrollBody = "Generate weekly or monthly payroll automatically from daily attendance logs."
    override val periodLabel = "Period Label"
    override val startDate = "Start Date"
    override val endDate = "End Date"
    override val grossWages = "Gross Wages"
    override val overtimeTotal = "Overtime"
    override val advancesTotal = "Advances Deducted"
    override val netPayable = "Net Payable"
    override val statusDraft = "Draft"
    override val statusApproved = "Approved & Posted"
    override val approveAndPost = "Approve & Post to Expenses"
    override val calculateFromAttendance = "Calculate Wages"
    override val payrollBreakdown = "Worker Breakdown"

    override val tabVehicles = "Pickups"
    override val tabFleetLogs = "Logs"
    override val addVehicle = "Add Pickup"
    override val emptyFleetTitle = "No pickup vehicles yet"
    override val emptyFleetBody = "Add your two small pickups to track fuel mileage, maintenance due dates, and daily routes."
    override val vehicleName = "Vehicle Name"
    override val plateNumber = "Reg. Number"
    override val odometerKm = "Odometer (km)"
    override val nextServiceKm = "Next Service (km)"
    override val nextServiceDate = "Service Due Date"
    override val insuranceDue = "Insurance Due"
    override val fitnessDue = "Fitness/PUC Due"
    override val fuelType = "Fuel Type"
    override val fuelEfficiency = "Efficiency"
    override val serviceDueBadge = "Service Due"
    override val logTypeFuel = "Fuel"
    override val logTypeMaintenance = "Maintenance"
    override val logTypeRoute = "Route"
    override val fuelLiters = "Fuel (Liters)"
    override val costAmount = "Cost (₹)"
    override val distanceKm = "Distance (km)"
    override val origin = "From / Origin"
    override val destination = "To / Market"
    override val driverName = "Driver Name"
    override val loadSummary = "Load (bunches/kg)"
    override val serviceTitle = "Service / Repair"
    override val emptyLogsTitle = "No vehicle logs yet"
    override val emptyLogsBody = "Log fuel fill-ups, oil changes, repairs, or daily market trips."

    override val tabLedger = "Ledger"
    override val tabReports = "Reports"
    override val tabAudit = "Audit"
    override val tabAccess = "Access"
    override val entrySale = "Sale"
    override val entryPurchase = "Purchase"
    override val entryExpense = "Expense"
    override val category = "Category"
    override val partyBuyerVendor = "Buyer / Vendor"
    override val subtotal = "Subtotal (₹)"
    override val taxAmount = "Tax Amount (₹)"
    override val totalAmount = "Total (₹)"
    override val paymentStatus = "Payment"
    override val statusPaid = "Paid"
    override val statusCredit = "Credit"
    override val emptyLedgerTitle = "No ledger entries yet"
    override val emptyLedgerBody = "Record banana sales, fertilizer purchases, and farm expenses with optional simple tax."
    override val periodWeekly = "Weekly"
    override val periodMonthly = "Monthly"
    override val periodYearly = "Yearly"
    override val profitAndLoss = "Profit & Loss Statement"
    override val revenueLabel = "Total Sales Revenue"
    override val purchasesLabel = "Purchases & Inputs"
    override val expensesLabel = "Operating Expenses"
    override val payrollCostLabel = "Payroll Posted"
    override val fuelMaintLabel = "Fleet Fuel & Service"
    override val netProfitLabel = "Net Profit"
    override val taxSummaryTitle = "Simple Tax Summary"
    override val outputTax = "Output Tax (Sales)"
    override val inputTax = "Input Tax (Purchases)"
    override val netTaxLabel = "Net Tax Payable"
    override val taxNote = "Optional simple tax totals logged per sale/purchase entry."
    override val inventorySummaryTitle = "Inventory Movement Summary"
    override val stockUnitsIn = "Stock In / Harvest"
    override val stockUnitsOut = "Sales / Out / Spoilage"
    override val emptyAuditTitle = "No audit entries yet"
    override val emptyAuditBody = "Every create, edit, delete, approval, and role change is permanently recorded here."
    override val auditModuleAll = "All"
    override val teamAccessTitle = "Team Access & Roles"
    override val addManagerEmail = "Add Manager Email"
    override val managerEmailHint = "manager@example.com"
    override val invitedManagers = "Authorized Managers"
    override val noManagersYet = "No manager invited yet. Add a Google email to grant Manager access."
    override val settingsTitle = "Workspace Settings"
    override val signedInAs = "Signed in as"
    override val currencyLabel = "Currency"
    override val useLocalAccount = "Create / Use Local Account (No Google)"
    override val localAccountTitle = "Local Farm Account"
    override val createLocalTab = "Create New"
    override val signInLocalTab = "Sign In"
    override val fullNameLabel = "Full Name"
    override val usernameLabel = "Username / Phone"
    override val passwordPinLabel = "Password / PIN (min 4 chars)"
    override val createLocalButton = "Create Local Account"
    override val signInLocalButton = "Sign In Locally"
    override val localModeBadge = "On-Device Local Mode"
    override val localModeNotice = "Data is saved privately on this phone only (no cloud sync)."
    override val addLocalManager = "Add Local Manager"
    override val localManagersTitle = "Local Manager Accounts"
    override val noLocalManagersYet = "No local manager account yet. Add one so a manager can sign in on this phone."
    override val orDivider = "or"
    override val recordAdvance = "Pay Advance"
    override val wageAdvanceTitle = "Record Wage Advance"
    override val advanceAmountLabel = "Advance Amount (₹)"
    override val addToExistingAdvance = "Add to existing"
    override val replaceAdvance = "Replace total"
    override val existingAdvanceOnDate = "Already paid on this date"
    override val newAdvanceTotal = "New day total"
    override val weeklyAdvancesTitle = "Weekly Advances (Last 7 Days)"
    override val weeklyPayrollImpact = "Weekly Payroll Preview"
    override val noWageUntilPresent = "No wage added until marked Present"
    override val outsideWeekRangeHint = "Date is outside the current 7-day range"
    override val selectWorkerLabel = "Select Worker"
    override val advanceShortBadge = "Adv"
    override val addPurchase = "Purchase"
    override val purchaseAreaLabel = "Purchase Area / Purpose"
    override val subCategoryLabel = "Sub-Category"
    override val areaFarming = "Farming"
    override val areaVehicle = "Vehicle"
    override val areaGeneral = "General"
    override val itemBoughtLabel = "Item Bought"
    override val forVehicleOptional = "For Pickup Vehicle (optional)"
    override val forPlotOptional = "For Banana Plot (optional)"
    override val shopVendorLabel = "Shop / Vendor"
    override val overtimeDialogTitle = "Add Overtime Hours"
    override val addOvertimeAction = "Add OT"
    override val overtimeWageLabel = "Overtime Hour Wage (₹/hr)"
    override val workerOtRateHint = "Leave 0 to use farm default"
    override val effectiveOtRateLabel = "OT Rate"
    override val autoRateTag = "Auto"
    override val customRateTag = "Custom"
    override val shiftHoursLabel = "Standard Shift Hours / Day"
    override val defaultDailyWageLabel = "Default Daily Wage (₹)"
    override val defaultLowStockLabel = "Default Low-Stock Alert"
    override val serviceAlertKmLabel = "Service Alert Before (km)"
    override val defaultTaxPercentLabel = "Default Tax Rate (%)"
    override val wagesOvertimeSection = "Wages & Overtime Rules"
    override val alertsDefaultsSection = "Alerts & Defaults"
    override val otPayPreviewLabel = "Overtime Pay"
    override val manageTeamAccess = "Manage Team Access"
    override val openSettingsLabel = "Settings"
    override val applyTaxLabel = "Apply"
    override val auditSummaryTab = "Summary"
    override val auditLogTab = "Activity Log"
    override val auditAllTime = "All Time"
    override val auditSectionOverview = "All"
    override val auditSectionSales = "Sales"
    override val auditSectionPurchases = "Purchases"
    override val auditSectionStock = "Stock"
    override val auditSectionWorkers = "Workers"
    override val auditSalesSummary = "Sales Summary"
    override val auditPurchaseSummary = "Purchase Summary"
    override val auditStockSummary = "Stock Summary"
    override val auditWorkersSummary = "Workers Audit"
    override val auditEntriesCount = "entries"
    override val auditTopBuyers = "Top Buyers"
    override val auditTopVendors = "Top Vendors"
    override val auditPaidLabel = "Paid"
    override val auditCreditLabel = "Credit"
    override val auditTaxCollected = "Output Tax"
    override val auditInputTax = "Input Tax"
    override val auditStockValue = "Est. Stock Value"
    override val auditLowStockItems = "Low Stock Items"
    override val auditDaysWorked = "Days Worked"
    override val auditBaseSalary = "Base Salary"
    override val auditLeavesLabel = "Leaves"
    override val auditAbsentLabel = "Absent"
    override val auditHalfDayLabel = "Half Days"
    override val auditNetSalary = "Net Salary"
    override val auditTotalPayroll = "Total Labor Summary"
    override val auditNoWorkersData = "No worker records in this period yet."
    override val auditNoSalesData = "No sales recorded in this period."
    override val auditNoPurchasesData = "No purchases recorded in this period."
    override val auditNoStockData = "No inventory items added yet."
    override val auditTapForDetails = "Tap card for breakdown"
    override val creditDuesFilter = "Credit Dues"
    override val creditDuesTitle = "Pending Credit & Dues"
    override val toCollectLabel = "To Collect (Sales)"
    override val toPayLabel = "To Pay (Vendor/Exp)"
    override val markPaidAction = "Mark Paid"
    override val settleCreditTitle = "Settle Credit Entry"
    override val settledDateLabel = "Paid Date"
    override val settlementNoteLabel = "Payment Mode / Ref (optional)"
    override val settledOnPrefix = "Paid on"
    override val pendingBillsCount = "unpaid"
    override val selectDateTitle = "Select Date"
    override val clearDateAction = "Clear"
    override val sharePdfAction = "Share PDF"
    override val shareWhatsappAction = "WhatsApp"
    override val shareReportTitle = "Share Report"
    override val shareFailedMsg = "Unable to open share dialog"
    override val recordPaymentAction = "Record Payment"
    override val recordPaymentTitle = "Record Payment / Settle"
    override val partialPaymentLabel = "Partial"
    override val fullBalanceLabel = "Full Balance"
    override val paymentAmountLabel = "Payment Amount (₹)"
    override val remainingDueLabel = "Remaining Due"
    override val paidSoFarLabel = "Paid so far"
    override val paymentHistoryTitle = "Payment History"
    override val partyBalancesTitle = "Party Balances"
    override val partiallyPaidBadge = "Partial"
    override val billsCountSuffix = "bills"
    override val invalidAmountError = "Enter a valid amount up to the remaining balance"
    override val fromDateLabel = "From Date"
    override val toDateLabel = "To Date"
    override val clearFiltersAction = "Clear Filters"
    override val dateRangeLast7Days = "7 Days"
    override val dateRangeLast30Days = "30 Days"
    override val filterDateLabel = "Date Filter"
    override val matchedCountPrefix = "Showing"
    override val lowStockFilter = "Low Stock"
    override val unmarkedLabel = "Unmarked"
    override val workerDetailsTitle = "Worker Details"
    override val attendanceHistoryTitle = "Attendance History"
    override val noAttendanceHistory = "No attendance records for this period."
    override val viewHistoryAction = "View History"
    override val allTimeLabel = "All Time"
    override val activeStatusBadge = "Active"
    override val inactiveStatusBadge = "Inactive"
    override val postToExpensesLabel = "Also post cost to Accounting Expenses"
    override val backupRestoreTitle = "Backup & Restore (JSON)"
    override val backupRestoreDesc = "Export your on-device farm data to a JSON file or restore it later."
    override val exportBackupAction = "Export Backup"
    override val restoreBackupAction = "Restore Backup"
    override val restoreConfirmTitle = "Restore Local Backup?"
    override val restoreConfirmBody = "This will replace your current on-device farm data with the selected backup file."
    override val backupExportedMsg = "Backup exported successfully"
    override val backupRestoredMsg = "Backup restored"
    override val backupFailedMsg = "Backup operation failed"
}

private object MalayalamStrings : FarmStrings {
    override val appName = "Pangadan Farm"
    override val tagline = "വാഴത്തോട്ടം, വാഹനം, വേതനം, കണക്കുകൾ"
    override val signInWithGoogle = "Google വഴി പ്രവേശിക്കുക"
    override val signOut = "പുറത്തിറങ്ങുക"
    override val ownerRole = "ഉടമ"
    override val managerRole = "മാനേജർ"
    override val setupWorkspaceTitle = "Pangadan Farm-ലേക്ക് സ്വാഗതം"
    override val setupWorkspaceSubtitle = "ഉടമയായി പുതിയ ഫാം ആരംഭിക്കാം, അല്ലെങ്കിൽ ക്ഷണിക്കപ്പെട്ട മാനേജറായി ചേരാം."
    override val createFarmButton = "ഫാം വർക്ക്‌സ്പേസ് തുടങ്ങുക"
    override val joinInvitedFarmTitle = "മാനേജർ ക്ഷണം ലഭിച്ചിട്ടുണ്ട്"
    override val joinFarmButton = "ഫാമിൽ ചേരുക"
    override val farmNameLabel = "ഫാമിന്റെ പേര്"
    override val defaultLangLabel = "പ്രാഥമിക ഭാഷ"
    override val loading = "ലോഡ് ചെയ്യുന്നു…"
    override val save = "സേവ് ചെയ്യുക"
    override val cancel = "റദ്ദാക്കുക"
    override val delete = "നീക്കം ചെയ്യുക"
    override val edit = "തിരുത്തുക"
    override val close = "അടയ്ക്കുക"
    override val add = "ചേർക്കുക"
    override val confirmDeleteTitle = "രേഖ നീക്കം ചെയ്യണോ?"
    override val confirmDeleteBody = "ഈ മാറ്റം ഓഡിറ്റ് ലോഗിൽ സ്ഥിരമായി രേഖപ്പെടുത്തും."
    override val search = "തിരയുക"
    override val all = "എല്ലാം"
    override val notes = "കുറിപ്പുകൾ"
    override val date = "തീയതി"
    override val today = "ഇന്ന്"
    override val retry = "വീണ്ടും ശ്രമിക്കുക"
    override val ownerOnlyNotice = "ഉടമയുടെ അനുമതി ആവശ്യമാണ്"
    override val savedSuccess = "വിജയകരമായി സേവ് ചെയ്തു"
    override val deletedSuccess = "നീക്കം ചെയ്ത് ഓഡിറ്റിൽ രേഖപ്പെടുത്തി"
    override val requiredFieldError = "ആവശ്യമായ വിവരങ്ങൾ നൽകുക"
    override val invalidNumberError = "ശരിയായ സംഖ്യകൾ നൽകുക"
    override val errorPrefix = "പിശക്"

    override val navHome = "ഹോം"
    override val navFarm = "ഫാം"
    override val navTeam = "ടീം"
    override val navFleet = "വാഹനം"
    override val navBooks = "കണക്ക്"

    override val greetingMorning = "ഫാം സംഗ്രഹം"
    override val netProfitThisMonth = "ഈ മാസത്തെ ലാഭം"
    override val salesIncome = "വിൽപ്പന"
    override val totalExpenses = "ചെലവുകൾ"
    override val stockBunches = "ശേഖരം"
    override val workersPresent = "ഇന്നത്തെ ഹാജർ"
    override val fleetAlerts = "സർവീസ് അറിയിപ്പ്"
    override val lowStockAlerts = "കുറഞ്ഞ സ്റ്റോക്ക്"
    override val quickActions = "വേഗത്തിലുള്ള പ്രവർത്തനങ്ങൾ"
    override val weeklyOverview = "ആഴ്ചയിലെ വിൽപ്പനയും ചെലവും"
    override val addSale = "പുതിയ വിൽപ്പന"
    override val addExpense = "ചെലവ്"
    override val markAttendance = "ഹാജർ"
    override val logFuel = "ഇന്ധനം"
    override val logHarvest = "വിളവെടുപ്പ്"
    override val addPlot = "പ്ലോട്ട് ചേർക്കുക"
    override val noAlertsTitle = "എല്ലാം ശരിയാണ്"
    override val noAlertsBody = "കുറഞ്ഞ സ്റ്റോക്കോ സർവീസ് കുടിശ്ശികയോ ഇല്ല."

    override val tabPlots = "പ്ലോട്ടുകൾ"
    override val tabInventory = "സ്റ്റോക്ക്"
    override val emptyPlotsTitle = "പ്ലോട്ടുകൾ ഇതുവരെയില്ല"
    override val emptyPlotsBody = "നേന്ത്രൻ, പൂവൻ, റോബസ്റ്റ തുടങ്ങി ആദ്യ പ്ലോട്ട് ചേർക്കുക."
    override val plotName = "പ്ലോട്ടിന്റെ പേര്"
    override val bananaVariety = "വാഴയിനം"
    override val areaAcres = "വിസ്തീർണ്ണം (ഏക്കർ)"
    override val plantedDate = "നട്ട തീയതി"
    override val expectedHarvest = "പ്രതീക്ഷിത വിളവെടുപ്പ്"
    override val growthStage = "വളർച്ചാ ഘട്ടം"
    override val bunchCount = "കുലകളുടെ എണ്ണം"
    override val recordHarvest = "വിളവെടുപ്പ് രേഖപ്പെടുത്തുക"
    override val harvestQty = "വിളവെടുത്ത അളവ്"
    override val stagePlanting = "നടീൽ"
    override val stageGrowing = "വളർച്ച"
    override val stageFlowering = "കുലച്ചത്"
    override val stageReady = "പാകമായി"
    override val stageHarvested = "വെട്ടിക്കഴിഞ്ഞു"
    override val emptyInventoryTitle = "സ്റ്റോക്ക് പട്ടിക ശൂന്യമാണ്"
    override val emptyInventoryBody = "വാഴക്കുലകൾ, വളങ്ങൾ, കീടനാശിനികൾ എന്നിവ ദിവസേന രേഖപ്പെടുത്താം."
    override val itemName = "സാധനത്തിന്റെ പേര്"
    override val itemCategory = "വിഭാഗം"
    override val catHarvest = "വിളവ്"
    override val catInput = "കാർഷിക വസ്തു"
    override val unitLabel = "യൂണിറ്റ്"
    override val unitBunches = "കുലകൾ"
    override val unitKg = "കിലോ"
    override val unitBags = "ചാക്ക്"
    override val unitLiters = "ലിറ്റർ"
    override val unitPieces = "എണ്ണം"
    override val currentStock = "നിലവിലെ സ്റ്റോക്ക്"
    override val lowStockAt = "മുന്നറിയിപ്പ് പരിധി"
    override val avgUnitCost = "ശരാശരി വില (₹)"
    override val adjustStock = "സ്റ്റോക്ക് മാറ്റം"
    override val stockIn = "സ്റ്റോക്ക് ഇൻ"
    override val stockOut = "സ്റ്റോക്ക് ഔട്ട്"
    override val spoilage = "കേടുപാട്"
    override val lowStockBadge = "കുറഞ്ഞ സ്റ്റോക്ക്"
    override val movementHistory = "നീക്കങ്ങളുടെ ചരിത്രം"
    override val linkInventoryItem = "സ്റ്റോക്കുമായി ബന്ധിപ്പിക്കുക"
    override val noneOption = "ഒന്നുമില്ല"
    override val quantity = "അളവ്"
    override val reason = "കാരണം / കുറിപ്പ്"

    override val tabWorkers = "തൊഴിലാളികൾ"
    override val tabAttendance = "ഹാജർ"
    override val tabPayroll = "വേതനം"
    override val emptyWorkersTitle = "തൊഴിലാളികളെ ചേർത്തിട്ടില്ല"
    override val emptyWorkersBody = "10-ൽ അധികം തൊഴിലാളികളുടെ ഹാജരും വേതനവും ജോലികളും നിയന്ത്രിക്കാൻ ചേർക്കുക."
    override val addWorker = "തൊഴിലാളിയെ ചേർക്കുക"
    override val workerName = "തൊഴിലാളിയുടെ പേര്"
    override val phone = "ഫോൺ നമ്പർ"
    override val roleSpecialty = "ജോലി / വിഭാഗം"
    override val dailyWage = "ദിവസക്കൂലി (₹)"
    override val activeWorker = "സജീവം"
    override val markAllPresent = "എല്ലാവർക്കും ഹാജർ"
    override val present = "ഹാജർ"
    override val halfDay = "അര ദിവസം"
    override val absent = "ഇല്ല"
    override val onLeave = "അവധി"
    override val dailyTask = "ഇന്നത്തെ ജോലി"
    override val overtimeHours = "ഓവർടൈം (മണിക്കൂർ)"
    override val advancePaid = "അഡ്വാൻസ് (₹)"
    override val payrollRun = "ശമ്പള പട്ടിക"
    override val createPayrollRun = "പുതിയ ശമ്പള പട്ടിക"
    override val emptyPayrollTitle = "ശമ്പള പട്ടികകളില്ല"
    override val emptyPayrollBody = "ഹാജർ വിവരങ്ങൾ അടിസ്ഥാനമാക്കി ആഴ്ച/മാസ വേതനം കണക്കാക്കാം."
    override val periodLabel = "കാലയളവ്"
    override val startDate = "ആരംഭ തീയതി"
    override val endDate = "അവസാന തീയതി"
    override val grossWages = "മൊത്തം കൂലി"
    override val overtimeTotal = "ഓവർടൈം"
    override val advancesTotal = "കുറച്ച അഡ്വാൻസ്"
    override val netPayable = "നൽകാനുള്ള തുക"
    override val statusDraft = "ഡ്രാഫ്റ്റ്"
    override val statusApproved = "അംഗീകരിച്ചു"
    override val approveAndPost = "അംഗീകരിച്ച് ചെലവിൽ ചേർക്കുക"
    override val calculateFromAttendance = "കണക്കാക്കുക"
    override val payrollBreakdown = "തൊഴിലാളി വിവരങ്ങൾ"

    override val tabVehicles = "പിക്കപ്പ്"
    override val tabFleetLogs = "ലോഗ്"
    override val addVehicle = "വാഹനം ചേർക്കുക"
    override val emptyFleetTitle = "വാഹനങ്ങൾ ചേർത്തിട്ടില്ല"
    override val emptyFleetBody = "ഇന്ധനക്ഷമത, അറ്റകുറ്റപ്പണി, റൂട്ട് എന്നിവ രേഖപ്പെടുത്താൻ പിക്കപ്പുകൾ ചേർക്കുക."
    override val vehicleName = "വാഹനത്തിന്റെ പേര്"
    override val plateNumber = "രജിസ്ട്രേഷൻ നമ്പർ"
    override val odometerKm = "ഓഡോമീറ്റർ (km)"
    override val nextServiceKm = "അടുത്ത സർവീസ് (km)"
    override val nextServiceDate = "സർവീസ് തീയതി"
    override val insuranceDue = "ഇൻഷുറൻസ് തീയതി"
    override val fitnessDue = "ഫിറ്റ്നസ് / PUC"
    override val fuelType = "ഇന്ധന ഇനം"
    override val fuelEfficiency = "മൈലേജ്"
    override val serviceDueBadge = "സർവീസ് വേണം"
    override val logTypeFuel = "ഇന്ധനം"
    override val logTypeMaintenance = "അറ്റകുറ്റപ്പണി"
    override val logTypeRoute = "റൂട്ട്"
    override val fuelLiters = "ഇന്ധനം (ലിറ്റർ)"
    override val costAmount = "തുക (₹)"
    override val distanceKm = "ദൂരം (km)"
    override val origin = "പുറപ്പെടൽ"
    override val destination = "ലക്ഷ്യസ്ഥാനം / മാർക്കറ്റ്"
    override val driverName = "ഡ്രൈവർ"
    override val loadSummary = "ലോഡ് (കുല/കിലോ)"
    override val serviceTitle = "സർവീസ് / റിപ്പയർ"
    override val emptyLogsTitle = "വാഹന ലോഗുകൾ ഇല്ല"
    override val emptyLogsBody = "ഇന്ധനം, സർവീസ്, ദൈനംദിന റൂട്ടുകൾ ഇവിടെ ചേർക്കുക."

    override val tabLedger = "ലെഡ്ജർ"
    override val tabReports = "റിപ്പോർട്ട്"
    override val tabAudit = "ഓഡിറ്റ്"
    override val tabAccess = "അംഗങ്ങൾ"
    override val entrySale = "വിൽപ്പന"
    override val entryPurchase = "വാങ്ങൽ"
    override val entryExpense = "ചെലവ്"
    override val category = "വിഭാഗം"
    override val partyBuyerVendor = "വാങ്ങുന്നയാൾ / വിൽക്കുന്നയാൾ"
    override val subtotal = "തുക (₹)"
    override val taxAmount = "നികുതി (₹)"
    override val totalAmount = "ആകെ തുക (₹)"
    override val paymentStatus = "പേയ്‌മെന്റ്"
    override val statusPaid = "ലഭിച്ചു / നൽകി"
    override val statusCredit = "കടം / ബാക്കി"
    override val emptyLedgerTitle = "കണക്കുകൾ ഇതുവരെയില്ല"
    override val emptyLedgerBody = "വിൽപ്പന, വളം വാങ്ങൽ, ചെലവുകൾ, നികുതി എന്നിവ ഇവിടെ രേഖപ്പെടുത്താം."
    override val periodWeekly = "ആഴ്ച"
    override val periodMonthly = "മാസം"
    override val periodYearly = "വർഷം"
    override val profitAndLoss = "ലാഭ-നഷ്ടക്കണക്ക് (P&L)"
    override val revenueLabel = "മൊത്തം വിൽപ്പന വരുമാനം"
    override val purchasesLabel = "വാങ്ങലുകൾ / വസ്തുക്കൾ"
    override val expensesLabel = "മറ്റ് ചെലവുകൾ"
    override val payrollCostLabel = "തൊഴിലാളി വേതനം"
    override val fuelMaintLabel = "ഇന്ധനവും സർവീസും"
    override val netProfitLabel = "അറ്റാദായം"
    override val taxSummaryTitle = "ലളിതമായ നികുതി സംഗ്രഹം"
    override val outputTax = "വിൽപ്പന നികുതി (Output)"
    override val inputTax = "വാങ്ങൽ നികുതി (Input)"
    override val netTaxLabel = "അടക്കാനുള്ള നികുതി"
    override val taxNote = "ഓരോ ബില്ലിലും നൽകിയ നികുതിയുടെ ആകെ സംഗ്രഹം."
    override val inventorySummaryTitle = "സ്റ്റോക്ക് ചലന സംഗ്രഹം"
    override val stockUnitsIn = "വന്നത് / വിളവെടുപ്പ്"
    override val stockUnitsOut = "പോയത് / വിൽപ്പന"
    override val emptyAuditTitle = "ഓഡിറ്റ് രേഖകളില്ല"
    override val emptyAuditBody = "എല്ലാ മാറ്റങ്ങളും അംഗീകാരങ്ങളും ഇവിടെ സ്ഥിരമായി രേഖപ്പെടുത്തും."
    override val auditModuleAll = "എല്ലാം"
    override val teamAccessTitle = "ഉടമ / മാനേജർ അനുമതികൾ"
    override val addManagerEmail = "മാനേജർ ഇമെയിൽ ചേർക്കുക"
    override val managerEmailHint = "manager@example.com"
    override val invitedManagers = "അംഗീകൃത മാനേജർമാർ"
    override val noManagersYet = "മാനേജറെ ചേർത്തിട്ടില്ല. Google ഇമെയിൽ ചേർക്കുക."
    override val settingsTitle = "ക്രമീകരണങ്ങൾ"
    override val signedInAs = "പ്രവേശിച്ച അക്കൗണ്ട്"
    override val currencyLabel = "നാണയം"
    override val useLocalAccount = "ലോക്കൽ അക്കൗണ്ട് ഉപയോഗിക്കുക (Google വേണ്ട)"
    override val localAccountTitle = "ലോക്കൽ ഫാം അക്കൗണ്ട്"
    override val createLocalTab = "പുതിയത് തുടങ്ങുക"
    override val signInLocalTab = "പ്രവേശിക്കുക"
    override val fullNameLabel = "മുഴുവൻ പേര്"
    override val usernameLabel = "യൂസർനെയിം / ഫോൺ"
    override val passwordPinLabel = "പാസ്‌വേഡ് / പിൻ (കുറഞ്ഞത് 4)"
    override val createLocalButton = "ലോക്കൽ അക്കൗണ്ട് തുടങ്ങുക"
    override val signInLocalButton = "പ്രവേശിക്കുക"
    override val localModeBadge = "ഓഫ്‌ലൈൻ ലോക്കൽ മോഡ്"
    override val localModeNotice = "വിവരങ്ങൾ ഈ ഫോണിൽ മാത്രമേ സൂക്ഷിക്കൂ (ക്ലൗഡ് സിങ്ക് ഇല്ല)."
    override val addLocalManager = "ലോക്കൽ മാനേജറെ ചേർക്കുക"
    override val localManagersTitle = "ലോക്കൽ മാനേജർ അക്കൗണ്ടുകൾ"
    override val noLocalManagersYet = "ലോക്കൽ മാനേജർ അക്കൗണ്ടില്ല. ഈ ഫോണിൽ ലോഗിൻ ചെയ്യാൻ ഒന്ന് ചേർക്കുക."
    override val orDivider = "അല്ലെങ്കിൽ"
    override val recordAdvance = "അഡ്വാൻസ് നൽകുക"
    override val wageAdvanceTitle = "കൂലി അഡ്വാൻസ് രേഖപ്പെടുത്തുക"
    override val advanceAmountLabel = "അഡ്വാൻസ് തുക (₹)"
    override val addToExistingAdvance = "നിലവിലുള്ളതിൽ കൂട്ടുക"
    override val replaceAdvance = "ആകെ മാറ്റുക"
    override val existingAdvanceOnDate = "ഈ തീയതിയിൽ നൽകിയത്"
    override val newAdvanceTotal = "പുതിയ ആകെ"
    override val weeklyAdvancesTitle = "ആഴ്ചയിലെ അഡ്വാൻസ് (7 ദിവസം)"
    override val weeklyPayrollImpact = "ആഴ്ച ശമ്പള പ്രിവ്യൂ"
    override val noWageUntilPresent = "ഹാജർ രേഖപ്പെടുത്തുന്നത് വരെ കൂലി ചേർക്കില്ല"
    override val outsideWeekRangeHint = "തിരഞ്ഞെടുത്ത തീയതി നിലവിലെ 7 ദിവസ പരിധിക്ക് പുറത്താണ്"
    override val selectWorkerLabel = "തൊഴിലാളിയെ തിരഞ്ഞെടുക്കുക"
    override val advanceShortBadge = "അഡ്വ."
    override val addPurchase = "വാങ്ങൽ"
    override val purchaseAreaLabel = "വാങ്ങൽ വിഭാഗം / ആവശ്യം"
    override val subCategoryLabel = "ഉപ-വിഭാഗം"
    override val areaFarming = "കൃഷി"
    override val areaVehicle = "വാഹനം"
    override val areaGeneral = "പൊതുവായത്"
    override val itemBoughtLabel = "വാങ്ങിയ സാധനം"
    override val forVehicleOptional = "ഏത് പിക്കപ്പിന് (ഐച്ഛികം)"
    override val forPlotOptional = "ഏത് പ്ലോട്ടിന് (ഐച്ഛികം)"
    override val shopVendorLabel = "കട / വിതരണക്കാരൻ"
    override val overtimeDialogTitle = "ഓവർടൈം മണിക്കൂർ ചേർക്കുക"
    override val addOvertimeAction = "OT ചേർക്കുക"
    override val overtimeWageLabel = "ഓവർടൈം കൂലി (₹/മണിക്കൂർ)"
    override val workerOtRateHint = "0 ആയാൽ ഫാം നിരക്ക് ഉപയോഗിക്കും"
    override val effectiveOtRateLabel = "OT നിരക്ക്"
    override val autoRateTag = "ഓട്ടോ"
    override val customRateTag = "ഇഷ്ടാനുസരണം"
    override val shiftHoursLabel = "ദിവസത്തിലെ ജോലി സമയം (മണിക്കൂർ)"
    override val defaultDailyWageLabel = "സാധാരണ ദിവസക്കൂലി (₹)"
    override val defaultLowStockLabel = "കുറഞ്ഞ സ്റ്റോക്ക് മുന്നറിയിപ്പ്"
    override val serviceAlertKmLabel = "സർവീസ് മുന്നറിയിപ്പ് (km മുമ്പ്)"
    override val defaultTaxPercentLabel = "സാധാരണ നികുതി നിരക്ക് (%)"
    override val wagesOvertimeSection = "കൂലി & ഓവർടൈം നിയമങ്ങൾ"
    override val alertsDefaultsSection = "മുന്നറിയിപ്പുകൾ & ക്രമീകരണങ്ങൾ"
    override val otPayPreviewLabel = "ഓവർടൈം തുക"
    override val manageTeamAccess = "ടീം അനുമതികൾ"
    override val openSettingsLabel = "ക്രമീകരണങ്ങൾ"
    override val applyTaxLabel = "ചേർക്കുക"
    override val auditSummaryTab = "സംഗ്രഹം"
    override val auditLogTab = "പ്രവർത്തന ലോഗ്"
    override val auditAllTime = "എല്ലാം"
    override val auditSectionOverview = "എല്ലാം"
    override val auditSectionSales = "വിൽപ്പന"
    override val auditSectionPurchases = "വാങ്ങൽ"
    override val auditSectionStock = "സ്റ്റോക്ക്"
    override val auditSectionWorkers = "തൊഴിലാളികൾ"
    override val auditSalesSummary = "വിൽപ്പന സംഗ്രഹം"
    override val auditPurchaseSummary = "വാങ്ങൽ സംഗ്രഹം"
    override val auditStockSummary = "സ്റ്റോക്ക് സംഗ്രഹം"
    override val auditWorkersSummary = "തൊഴിലാളി ഓഡിറ്റ്"
    override val auditEntriesCount = "രേഖകൾ"
    override val auditTopBuyers = "പ്രധാന വാങ്ങലുകാർ"
    override val auditTopVendors = "പ്രധാന വിതരണക്കാർ"
    override val auditPaidLabel = "നൽകിയത്"
    override val auditCreditLabel = "കടം"
    override val auditTaxCollected = "വിൽപ്പന നികുതി"
    override val auditInputTax = "വാങ്ങൽ നികുതി"
    override val auditStockValue = "സ്റ്റോക്ക് മൂല്യം"
    override val auditLowStockItems = "കുറഞ്ഞ സ്റ്റോക്ക്"
    override val auditDaysWorked = "ജോലി ദിവസങ്ങൾ"
    override val auditBaseSalary = "അടിസ്ഥാന കൂലി"
    override val auditLeavesLabel = "അവധി"
    override val auditAbsentLabel = "ഹാജരാകാത്തത്"
    override val auditHalfDayLabel = "അര ദിവസം"
    override val auditNetSalary = "ലഭിക്കാനുള്ള കൂലി"
    override val auditTotalPayroll = "മൊത്തം തൊഴിലാളി സംഗ്രഹം"
    override val auditNoWorkersData = "ഈ കാലയളവിൽ തൊഴിലാളി രേഖകളില്ല."
    override val auditNoSalesData = "ഈ കാലയളവിൽ വിൽപ്പന രേഖകളില്ല."
    override val auditNoPurchasesData = "ഈ കാലയളവിൽ വാങ്ങൽ രേഖകളില്ല."
    override val auditNoStockData = "സ്റ്റോക്ക് സാധനങ്ങൾ ചേർത്തിട്ടില്ല."
    override val auditTapForDetails = "വിശദാംശങ്ങൾക്ക് തൊടുക"
    override val creditDuesFilter = "കടം / ബാക്കി"
    override val creditDuesTitle = "ലഭിക്കാനും നൽകാനുമുള്ള ബാക്കി"
    override val toCollectLabel = "കിട്ടാനുള്ളത് (വിൽപ്പന)"
    override val toPayLabel = "കൊടുക്കാനുള്ളത് (വാങ്ങൽ/ചെലവ്)"
    override val markPaidAction = "അടച്ചതായി മാറ്റുക"
    override val settleCreditTitle = "ബിൽ തീർപ്പാക്കുക"
    override val settledDateLabel = "അടച്ച തീയതി"
    override val settlementNoteLabel = "പേയ്‌മെന്റ് വിവരം (ഐച്ഛികം)"
    override val settledOnPrefix = "അടച്ച തീയതി"
    override val pendingBillsCount = "ബാക്കി"
    override val selectDateTitle = "തീയതി തിരഞ്ഞെടുക്കുക"
    override val clearDateAction = "മായ്ക്കുക"
    override val sharePdfAction = "PDF പങ്കിടുക"
    override val shareWhatsappAction = "WhatsApp"
    override val shareReportTitle = "റിപ്പോർട്ട് പങ്കിടുക"
    override val shareFailedMsg = "പങ്കിടാൻ കഴിഞ്ഞില്ല"
    override val recordPaymentAction = "പേയ്‌മെന്റ് രേഖപ്പെടുത്തുക"
    override val recordPaymentTitle = "പേയ്‌മെന്റ് / ബിൽ തീർപ്പാക്കൽ"
    override val partialPaymentLabel = "ഭാഗികം"
    override val fullBalanceLabel = "മുഴുവൻ തുക"
    override val paymentAmountLabel = "നൽകിയ തുക (₹)"
    override val remainingDueLabel = "ബാക്കിയുള്ള തുക"
    override val paidSoFarLabel = "ഇതുവരെ അടച്ചത്"
    override val paymentHistoryTitle = "പേയ്‌മെന്റ് വിവരങ്ങൾ"
    override val partyBalancesTitle = "കക്ഷികളുടെ ബാക്കി"
    override val partiallyPaidBadge = "ഭാഗികം"
    override val billsCountSuffix = "ബില്ലുകൾ"
    override val invalidAmountError = "ബാക്കി തുകയ്ക്കുള്ളിൽ ശരിയായ സംഖ്യ നൽകുക"
    override val fromDateLabel = "മുതൽ തീയതി"
    override val toDateLabel = "വരെ തീയതി"
    override val clearFiltersAction = "ഫിൽട്ടർ നീക്കുക"
    override val dateRangeLast7Days = "7 ദിവസം"
    override val dateRangeLast30Days = "30 ദിവസം"
    override val filterDateLabel = "തീയതി ഫിൽട്ടർ"
    override val matchedCountPrefix = "കാണിക്കുന്നത്"
    override val lowStockFilter = "കുറഞ്ഞ സ്റ്റോക്ക്"
    override val unmarkedLabel = "രേഖപ്പെടുത്താത്തത്"
    override val workerDetailsTitle = "തൊഴിലാളി വിവരങ്ങൾ"
    override val attendanceHistoryTitle = "ഹാജർ ചരിത്രം"
    override val noAttendanceHistory = "ഈ കാലയളവിൽ ഹാജർ രേഖകളില്ല."
    override val viewHistoryAction = "ചരിത്രം കാണുക"
    override val allTimeLabel = "മുഴുവൻ"
    override val activeStatusBadge = "സജീവം"
    override val inactiveStatusBadge = "നിഷ്ക്രിയം"
    override val postToExpensesLabel = "ചെലവ് കണക്കുപുസ്തകത്തിലും ചേർക്കുക"
    override val backupRestoreTitle = "ബാക്കപ്പ് & റീസ്റ്റോർ (JSON)"
    override val backupRestoreDesc = "നിങ്ങളുടെ ഫോണിലെ ഫാം ഡാറ്റ JSON ഫയലായി സൂക്ഷിക്കുകയോ തിരികെ എടുക്കുകയോ ചെയ്യാം."
    override val exportBackupAction = "ബാക്കപ്പ് സേവ് ചെയ്യുക"
    override val restoreBackupAction = "റീസ്റ്റോർ ചെയ്യുക"
    override val restoreConfirmTitle = "ബാക്കപ്പ് റീസ്റ്റോർ ചെയ്യണോ?"
    override val restoreConfirmBody = "തിരഞ്ഞെടുത്ത ബാക്കപ്പ് ഫയൽ നിലവിലെ ഫോൺ ഡാറ്റയ്ക്ക് പകരം ചേർക്കും."
    override val backupExportedMsg = "ബാക്കപ്പ് വിജയകരമായി സേവ് ചെയ്തു"
    override val backupRestoredMsg = "ബാക്കപ്പ് തിരികെ എടുത്തു"
    override val backupFailedMsg = "ബാക്കപ്പ് പരാജയപ്പെട്ടു"
}

fun stringsFor(language: AppLanguage): FarmStrings =
    if (language == AppLanguage.MALAYALAM) MalayalamStrings else EnglishStrings
