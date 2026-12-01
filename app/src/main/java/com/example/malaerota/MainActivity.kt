package com.example.malaerota

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.compareTo
import kotlin.text.set
import java.math.RoundingMode

internal enum class Nav(val label:String,
    val icon:androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("Início",Icons.Outlined.Home),
    BAG("Bagagem",Icons.Outlined.Luggage),
    COST("Despesas",Icons.Outlined.AccountBalanceWallet),
    BOOK("Reservas",Icons.AutoMirrored.Outlined.EventNote)
}

class MainActivity: ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme=lightColorScheme(primary=teal,
                    onPrimary=white,
                    secondary=ink,
                    background=bg,
                    onBackground=ink,
                    surface=white,
                    onSurface=ink,
                    surfaceVariant=mint,
                    onSurfaceVariant=muted,
                    error=Color(0xFFB74242))) {
                AuthenticationGate(this@MainActivity)
            }
        }
    }


}

@Composable
private fun AuthenticationGate(activity: MainActivity) {
    val accountManager = remember { LocalAccountManager(activity) }
    var session by remember { mutableStateOf(accountManager.currentSession()) }
    if (session == null) {
        LocalAuthScreen(accountManager) { session = it }
    } else {
        val activeSession = session!!
        val store = remember(activeSession.storageKey) { Store(activity, activeSession.storageKey) }
        DisposableEffect(store) {
            onDispose { store.close() }
        }
        App(store, activeSession.email) {
            accountManager.signOut()
            session = null
        }
    }
}

@Composable private fun App(d:Store, accountEmail:String, onLogout:()->Unit) {
    val localScope = rememberCoroutineScope()
    var page by remember {
        mutableIntStateOf(1)
    }
    val stack=remember {
        mutableStateListOf<Int>()
    }
    var tripEdit by remember {
        mutableLongStateOf(0L)
    }
    var pendingShortenedTrip by remember {
        mutableStateOf<Trip?>(null)
    }
    var bookingEdit by remember {
        mutableLongStateOf(0L)
    }
    var bookingView by remember {
        mutableLongStateOf(0L)
    }
    var expenseView by remember {
        mutableLongStateOf(0L)
    }
    var day by remember {
        mutableIntStateOf(1)
    }
    var activityEdit by remember {
        mutableLongStateOf(0L)
    }
    var showBag by remember {
        mutableStateOf(false)
    }
    var showActivity by remember {
        mutableStateOf(false)
    }
    var confirm by remember {
        mutableStateOf("")
    }
    var archive by remember {
        mutableStateOf(false)
    }
    var a by remember {
        mutableStateOf("")
    }
    var b by remember {
        mutableStateOf("")
    }
    var c by remember {
        mutableStateOf("")
    }
    var e by remember {
        mutableStateOf("")
    }
    var f by remember {
        mutableStateOf("")
    }
    var err by remember {
        mutableStateOf("")
    }
    var expenseCurrency by remember { mutableStateOf("EUR") }
    var expenseConversion by remember { mutableStateOf<ConvertedAmount?>(null) }
    var expenseConversionLoading by remember { mutableStateOf(false) }
    fun go(n:Int) {
        stack.add(page)
        page=n
        err=""
    }
    fun back() {
        if(stack.isNotEmpty())page=stack.removeAt(stack.lastIndex)else page=2
    }
    fun tab(n:Nav) {
        page=when(n) {
            Nav.HOME->2
            Nav.BAG->7
            Nav.COST->10
            Nav.BOOK->13
        }
        stack.clear()
    }
    fun loadForm(x:String,
        y:String="",
        z:String="",
        w:String="",
        v:String="") {
        a=x
        b=y
        c=z
        e=w
        f=v
        err=""
    }
    fun convertExpenseAmount() {
        val entered = c.trim().replace(',', '.').toBigDecimalOrNull()
        if (entered == null || entered <= BigDecimal.ZERO) {
            err = "Indica um montante acima de zero para converter."
            expenseConversion = null
            return
        }
        val currency = expenseCurrency
        localScope.launch {
            expenseConversionLoading = true
            err = ""
            try {
                val rate = CurrencyApi.rateToEuro(currency)
                expenseConversion = ConvertedAmount(
                    originalAmount = entered,
                    currencyCode = currency,
                    rate = rate,
                    amountInEuro = entered.multiply(rate.value).setScale(2, RoundingMode.HALF_UP),
                )
            } catch (error: Exception) {
                expenseConversion = null
                err = error.message?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível consultar a taxa. Verifica a ligação à internet."
            } finally {
                expenseConversionLoading = false
            }
        }
    }
    BackHandler(page!=1) {
        back()
    }
    val t=d.trip
    val navVisible=page in listOf(2,
        6,
        7,
        10,
        13,
        19)
    Scaffold(containerColor=bg,
        bottomBar= {
            if(navVisible)NavigationBar(containerColor=white) {
                Nav.entries.forEach {
                    n->val sel=when(n) {
                        Nav.HOME->page==2||page==6
                        Nav.BAG->page in listOf(7,
                            8,
                            9)
                        Nav.COST->page in listOf(10,
                            11,
                            12)
                        Nav.BOOK->page in listOf(13,
                            14,
                            15)
                    }
                    NavigationBarItem(selected=sel,
                        onClick= {
                            tab(n)
                        }
                        ,
                        icon= {
                            Icon(n.icon,contentDescription=n.label)
                        }
                        ,
                        label= {
                            Text(n.label,
                                fontSize=11.sp)
                        }
                        ,
                        colors=NavigationBarItemDefaults.colors(selectedIconColor=teal,
                            selectedTextColor=teal,
                            indicatorColor=mint))
                }
            }
        }
    ) {
        pad->
        Column(Modifier.fillMaxSize().padding(pad)) {
            when(page) {
                1->Opening {
                    go(2)
                }
                2->Trips(d,
                    {
                        loadForm("",
                            "",
                            "",
                            "")
                        tripEdit=0
                        go(3)
                    }
                    ,
                    {
                        d.select(it)
                        go(6)
                    }
                    ,
                    {
                        id->tripEdit=id
                        val x=d.trips.first {
                            it.id==id
                        }
                        loadForm(x.name,
                            x.dest,
                            x.start,
                            x.end
                        )
                        go(3)
                    }
                    ,
                    {
                        go(18)
                    }
                )
                3->TripFormScreen(tripEdit!=0L,a,b,c,e,err,{a=it},{b=it},{c=it},{e=it},{err=it}, {
                    if(b.isBlank()||!validTripDates(c,e)) err="Indica o destino e datas válidas (DD/MM/AAAA). A viagem deve durar entre 1 e $MAX_TRIP_DAYS dias."
                    else {
                        val old=d.trips.firstOrNull { it.id==tripEdit }
                        val updated=old?.copy(name=a.ifBlank { "Viagem a "+b },dest=b,start=c,end=e)
                            ?: Trip(System.currentTimeMillis(),a.ifBlank { "Viagem a "+b },b,c,e)
                        val affected=if(old!=null) d.activities.filter { it.day>tripDayCount(updated) } else emptyList()
                        if(affected.isNotEmpty()) pendingShortenedTrip=updated
                        else { d.putTrip(updated); go(6) }
                    }
                }, { back() })
                4->LogisticsFormScreen(a,b,c,err,{a=it},{b=it},{c=it},{err=it},{
                    val travelers=positiveTravelerCount(c)
                    if(travelers==null) err="Indica um número inteiro de viajantes superior a zero."
                    else {
                        t?.let { d.putTrip(it.copy(transport=a,stay=b,people=travelers)) }
                        back()
                    }
                },{back()})
                5->BudgetSetupScreen(a,err,{a=it},{err=it},{
                    val value=a.replace(',','.').toDoubleOrNull()
                    if(value==null||value<0) err="Introduz um valor válido."
                    else { t?.let { d.putTrip(it.copy(budget=value)) }; back() }
                },{back()})
                6->Overview(t,
                    d,
                    {
                        tripEdit=t?.id?:0
                        val x=t
                        loadForm(x?.name?:"",
                            x?.dest?:"",
                            x?.start ?:"",
                            x?.end ?:"")
                        go(3)
                    }
                    ,
                    {
                        val x=t
                        loadForm(x?.transport?:"",
                            x?.stay?:"",
                            x?.people?.toString()?:"1")
                        go(4)
                    }
                    ,
                    {
                        val x=t
                        loadForm(x?.budget?.toString()?:"")
                        go(5)
                    }
                    ,
                    {
                        go(7)
                    }
                    ,
                    {
                        go(10)
                    }
                    ,
                    {
                        go(13)
                    }
                    ,
                    {
                        go(19)
                    }
                    ,
                    {
                        go(16)
                    }
                    ,
                    {
                        go(17)
                    }
                )
                7->BagPage(d,
                    {
                        showBag=true
                    }
                    ,
                    {
                        go(8)
                    }
                    ,
                    {
                        go(9)
                    }
                    ,
                    {
                        confirm="item:"+it
                    }
                )
                8->PackingQuantityScreen(d,{back()})
                9->PackingReviewScreen(d.items,{back()})
                10->ExpensesPage(t,
                    d,
                    {
                        loadForm("",
                            "Alimentação",
                            "",
                            "Hoje")
                        expenseCurrency="EUR"
                        expenseConversion=null
                        go(11)
                    }
                    ,
                    {
                        expenseView=0
                        go(12)
                    }
                    ,
                    {
                        loadForm(t?.budget?.toString()?:"")
                        go(5)
                    }
                )
                11->ExpenseFormScreen(
                    expenseView==0L,a,b,c,e,err,expenseCurrency,expenseConversion,expenseConversionLoading,
                    {a=it},{b=it},{c=it;expenseConversion=null},{e=it},
                    { code -> expenseCurrency=code;expenseConversion=null;err="" },
                    { convertExpenseAmount() },
                    {
                    val entered=c.trim().replace(',','.').toBigDecimalOrNull()
                    val conversion=expenseConversion
                    val validConversion=conversion!=null && conversion.currencyCode==expenseCurrency && conversion.originalAmount.compareTo(entered ?: BigDecimal.ZERO)==0
                    if(a.isBlank()||entered==null||entered<=BigDecimal.ZERO) err="Indica uma descrição e um valor acima de zero."
                    else if(expenseCurrency!="EUR"&&!validConversion) err="Converte o montante antes de guardar."
                    else {
                        val old=d.expenses.firstOrNull { it.id==expenseView }
                        val eurAmount=if(expenseCurrency=="EUR") entered else conversion!!.amountInEuro
                        val item=Expense(
                            old?.id?:System.currentTimeMillis(),a,b,eurAmount.toDouble(),e.ifBlank { "Hoje" },
                            if(expenseCurrency=="EUR") null else entered.toDouble(),
                            if(expenseCurrency=="EUR") null else expenseCurrency,
                            if(expenseCurrency=="EUR") null else conversion!!.rate.value.toDouble(),
                            if(expenseCurrency=="EUR") null else conversion!!.rate.date
                        )
                        val index=d.expenses.indexOfFirst { it.id==item.id }
                        if(index<0) d.expenses.add(0,item) else d.expenses[index]=item
                        d.saveExpenses(); expenseView=0; back()
                    }
                },{expenseView=0;back()})
                12->HistoryPage(d,
                    {
                        id->expenseView=id
                        val x=d.expenses.first {
                            it.id==id
                        }
                        loadForm(x.name,
                            x.category,
                            x.originalAmount?.toString() ?: x.amount.toString(),
                            x.date)
                        expenseCurrency=x.originalCurrency ?: "EUR"
                        expenseConversion=if(x.originalAmount!=null&&x.originalCurrency!=null&&x.exchangeRate!=null&&x.rateDate!=null) {
                            val original=BigDecimal.valueOf(x.originalAmount)
                            val rate=ExchangeRate(x.rateDate,BigDecimal.valueOf(x.exchangeRate))
                            ConvertedAmount(original,x.originalCurrency,rate,BigDecimal.valueOf(x.amount))
                        } else null
                        go(11)
                    }
                    ,
                    {
                        confirm="expense:"+it
                    }
                )
                13->BookingPage(d,
                    {
                        bookingEdit=0
                        loadForm("",
                            "",
                            "",
                            "",
                            "")
                        go(14)
                    }
                    ,
                    {
                        bookingView=it
                        go(15)
                    }
                    ,
                    {
                        id->bookingEdit=id
                        val x=d.bookings.first {
                            it.id==id
                        }
                        loadForm(x.name,
                            x.type,
                            x.dates,
                            x.ref,
                            x.notes)
                        go(14)
                    }
                    ,
                    {
                        confirm="booking:"+it
                    }
                )
                14->ReservationFormScreen(bookingEdit==0L,a,b,c,e,f,err,{a=it},{b=it},{c=it},{e=it},{f=it},{err=it},{
                    if(a.isBlank()) err="Indica o nome."
                    else {
                        val old=d.bookings.firstOrNull { it.id==bookingEdit }
                        val item=Booking(old?.id?:System.currentTimeMillis(),a,b,c,e,f)
                        val index=d.bookings.indexOfFirst { it.id==item.id }
                        if(index<0) d.bookings.add(item) else d.bookings[index]=item
                        d.saveBookings(); back()
                    }
                },{back()})
                15->BookingDetail(d.bookings.firstOrNull {
                        it.id==bookingView
                    }
                    ,
                    {
                        val id=bookingView
                        val x=d.bookings.firstOrNull {
                            it.id==id
                        }
                        bookingEdit=id
                        loadForm(x?.name?:"",
                            x?.type?:"",
                            x?.dates?:"",
                            x?.ref?:"",
                            x?.notes?:"")
                        go(14)
                    }
                    ,
                    {
                        confirm="booking:"+bookingView
                        back()
                    }
                )
                16->OfflinePage(t,
                    d,
                    {
                        back()
                    }
                )
                17->CompletePage(t,
                    d,
                    {
                        archive=true
                    }
                    ,
                    {
                        back()
                    }
                )
                18->SettingsPage(
                    back={ back() },
                    reset={ confirm="reset" },
                    accountEmail=accountEmail,
                    logout=onLogout
                )
                19->ItineraryPage(d,
                    day,
                    {
                        day=it
                    }
                    ,
                    {
                        activityEdit=0
                        showActivity=true
                    }
                    ,
                    {
                        activityEdit=it
                        showActivity=true
                    }
                    ,
                    {
                        confirm="activity:"+it
                    }
                )
            }
        }
        if(showBag)BagAddDialog( {
                showBag=false
            }
        ) {
            d.items.add(it)
            d.saveItems()
            showBag=false
        }
        if(showActivity) {
            val old=d.activities.firstOrNull {
                it.id==activityEdit
            }
            ActivityDialog(old, day, tripDayCount(t),

                {
                    showActivity=false
                }
            ) {
                x->val i=d.activities.indexOfFirst {
                    it.id==x.id
                }
                if (i < 0) d.activities.add(x) else d.activities[i] = x
                d.saveActivities()
                showActivity=false
            }
        }
        pendingShortenedTrip?.let { updated ->
            val affected=d.activities.filter { it.day>tripDayCount(updated) }
            ResolveOutOfRangeActivitiesDialog(
                activities=affected,
                newDayCount=tripDayCount(updated),
                onDismiss={pendingShortenedTrip=null},
                onConfirm={newDays,deletedIds->
                    d.activities.removeAll { it.id in deletedIds }
                    for(index in d.activities.indices) {
                        val activity=d.activities[index]
                        newDays[activity.id]?.let { targetDay -> d.activities[index]=activity.copy(day=targetDay) }
                    }
                    d.saveActivities()
                    d.putTrip(updated)
                    pendingShortenedTrip=null
                    go(6)
                }
            )
        }
        if(confirm.isNotBlank())ConfirmDialog(if(confirm=="reset")"Limpar listas da viagem?" else "Eliminar registo?",
            {
                val parts=confirm.split(":")
                val id=parts.getOrNull(1)?.toLongOrNull()
                when(parts[0]) {
                    "item"->d.items.removeAll {
                        it.id==id
                    }
                    "expense"->d.expenses.removeAll {
                        it.id==id
                    }
                    "booking"->d.bookings.removeAll {
                        it.id==id
                    }
                    "activity"->d.activities.removeAll {
                        it.id==id
                    }
                    "reset"-> {
                        d.items.clear()
                        d.expenses.clear()
                        d.bookings.clear()
                        d.activities.clear()
                    }
                }
                d.saveItems()
                d.saveExpenses()
                d.saveBookings()
                d.saveActivities()
                confirm=""
            }
            ,
            {
                confirm=""
            }
        )
        if(archive)ConfirmDialog("Arquivar viagem concluída?",
            {
                t?.let {
                    d.putTrip(it.copy(archived=true))
                }
                archive=false
                page=2
                stack.clear()
            }
            ,
            {
                archive=false
            }
        )
    }
}


