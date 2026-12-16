package com.parker.myfunds

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.UUID

private const val API = "https://gngqkkxryueyvkfktjrv.supabase.co"
private const val KEY = "sb_publishable_dfCOnAGxJ6HggFOQ7aq82A_McXYzN13"
private val bg=Color(0xFF0D120F); private val card=Color(0xFF141B17); private val deep=Color(0xFF1B2B20)
private val fg=Color(0xFFF1F5F1); private val muted=Color(0xFF91A096); private val green=Color(0xFF83D49A); private val red=Color(0xFFF09A9A)
private val cats=listOf("Food","Transport","Accommodation","Data & airtime","Education","Entertainment","Shopping","Health","Allowance","Salary","Other")
private fun cash(n:Double)=NumberFormat.getCurrencyInstance(Locale("en","GH")).format(n)
data class Tx(val id:String=UUID.randomUUID().toString(),val title:String,val amount:Double,val type:String,val category:String,val date:String)
data class Budget(val id:String=UUID.randomUUID().toString(),val category:String,val limit:Double)
data class Goal(val id:String=UUID.randomUUID().toString(),val name:String,val target:Double,val saved:Double=0.0)
data class Wallet(val tx:List<Tx> = emptyList(),val budgets:List<Budget> = emptyList(),val goals:List<Goal> = emptyList())
data class Account(val token:String,val uid:String,val email:String,val name:String,val refreshToken:String="",val expiresAt:Long=0L)

private fun Wallet.json()=JSONObject().put("transactions",JSONArray().also{a->tx.forEach{a.put(JSONObject().put("id",it.id).put("title",it.title).put("amount",it.amount).put("type",it.type).put("category",it.category).put("date",it.date))}}).put("budgets",JSONArray().also{a->budgets.forEach{a.put(JSONObject().put("id",it.id).put("category",it.category).put("limit",it.limit))}}).put("goals",JSONArray().also{a->goals.forEach{a.put(JSONObject().put("id",it.id).put("name",it.name).put("target",it.target).put("saved",it.saved))}})
private fun JSONObject.wallet():Wallet {
 fun read(k:String)=optJSONArray(k)?:JSONArray()
 val t=buildList{val a=read("transactions");for(i in 0 until a.length()){val x=a.getJSONObject(i);add(Tx(x.optString("id"),x.optString("title"),x.optDouble("amount"),x.optString("type"),x.optString("category"),x.optString("date")))}}
 val b=buildList{val a=read("budgets");for(i in 0 until a.length()){val x=a.getJSONObject(i);add(Budget(x.optString("id"),x.optString("category"),x.optDouble("limit")))}}
 val g=buildList{val a=read("goals");for(i in 0 until a.length()){val x=a.getJSONObject(i);add(Goal(x.optString("id"),x.optString("name"),x.optDouble("target"),x.optDouble("saved")))}}
 return Wallet(t,b,g)
}
private suspend fun api(path:String,method:String="GET",token:String?=null,body:JSONObject?=null,prefer:String?=null):String=withContext(Dispatchers.IO){
 val c=URL(API+path).openConnection() as HttpURLConnection;c.requestMethod=method;c.connectTimeout=15000;c.readTimeout=20000
 c.setRequestProperty("apikey",KEY);c.setRequestProperty("Authorization","Bearer "+(token?:KEY));c.setRequestProperty("Content-Type","application/json")
 if(prefer!=null)c.setRequestProperty("Prefer",prefer)
 if(body!=null){c.doOutput=true;c.outputStream.use{it.write(body.toString().toByteArray())}}
 val code=c.responseCode;val stream=if(code in 200..299)c.inputStream else c.errorStream;val result=stream?.bufferedReader()?.use{it.readText()}?:"";c.disconnect()
 if(code !in 200..299)throw Exception(runCatching{JSONObject(result).optString("message").ifBlank{JSONObject(result).optString("msg")}}.getOrDefault(result).ifBlank{"Request failed: "+code})
 result
}
private suspend fun authenticate(email:String,password:String,signup:Boolean,name:String):Account{
 val body=JSONObject().put("email",email).put("password",password)
 val path=if(signup)"/auth/v1/signup" else "/auth/v1/token?grant_type=password"
 if(signup)body.put("data",JSONObject().put("full_name",name))
 val j=JSONObject(api(path,"POST",body=body));val u=j.optJSONObject("user")?:throw Exception("Account response missing")
 val token=j.optString("access_token");if(token.isBlank())throw Exception("Account created. Confirm your email if required, then sign in.")
 return Account(token,u.optString("id"),email,name.ifBlank{email.substringBefore("@")},j.optString("refresh_token"),System.currentTimeMillis()/1000+j.optLong("expires_in",3600))
}
private suspend fun refreshSession(a:Account):Account {
 if((a.expiresAt==0L && a.refreshToken.isBlank()) || a.expiresAt>System.currentTimeMillis()/1000+90L) return a
 if(a.refreshToken.isBlank()) throw Exception("Your session expired. Please sign in again.")
 val j=JSONObject(api("/auth/v1/token?grant_type=refresh_token","POST",body=JSONObject().put("refresh_token",a.refreshToken)))
 val user=j.optJSONObject("user")
 return a.copy(token=j.getString("access_token"),refreshToken=j.optString("refresh_token",a.refreshToken),expiresAt=System.currentTimeMillis()/1000+j.optLong("expires_in",3600),uid=user?.optString("id")?.takeIf{it.isNotBlank()}?:a.uid)
}
private suspend fun download(a:Account):Wallet {
 val rows=JSONArray(api("/rest/v1/user_data?select=data&user_id=eq."+a.uid+"&limit=1",token=a.token))
 return if(rows.length()==0)Wallet() else rows.getJSONObject(0).optJSONObject("data")?.wallet()?:Wallet()
}
private suspend fun upload(a:Account,w:Wallet) {
 val body=JSONObject().put("user_id",a.uid).put("data",w.json()).put("updated_at",java.time.Instant.now().toString())
 api("/rest/v1/user_data?on_conflict=user_id","POST",a.token,body,"resolution=merge-duplicates,return=minimal")
}
private fun mergeWallet(remote:Wallet,local:Wallet):Wallet {
 val tx=(remote.tx+local.tx).associateBy{it.id}.values.toList()
 val budgets=(remote.budgets+local.budgets).associateBy{it.id}.values.toList()
 val goals=(remote.goals+local.goals).associateBy{it.id}.values.toList()
 return Wallet(tx,budgets,goals)
}

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);val p=getSharedPreferences("myfunds",MODE_PRIVATE)
 setContent{App(
 load={val uid=p.getString("uid","")?:"";val key=if(uid.isBlank())"guest" else "wallet_$uid";runCatching{JSONObject(p.getString(key,"{}")!!).wallet()}.getOrDefault(Wallet())},
 save={p.edit().putString("guest",it.json().toString()).putString("wallet_guest",it.json().toString()).apply()},
 loadGuest={runCatching{JSONObject(p.getString("guest","{}")!!).wallet()}.getOrDefault(Wallet())},
 saveCache={uid,wallet->p.edit().putString("wallet_$uid",wallet.json().toString()).apply()},
 markPending={uid->p.edit().putBoolean("pending_$uid",true).apply()},
 clearPending={uid->p.edit().remove("pending_$uid").apply()},
 loadPending={uid->p.getBoolean("pending_$uid",false)},
 clearGuest={p.edit().remove("guest").remove("wallet_guest").apply()},
 account={val token=p.getString("token","")?:"";if(token.isBlank())null else Account(token,p.getString("uid","")?:"",p.getString("email","")?:"",p.getString("name","")?:"",p.getString("refresh","")?:"",p.getLong("expires",0L))},
 store={a->if(a==null)p.edit().remove("token").remove("uid").remove("email").remove("name").remove("refresh").remove("expires").apply() else p.edit().putString("token",a.token).putString("uid",a.uid).putString("email",a.email).putString("name",a.name).putString("refresh",a.refreshToken).putLong("expires",a.expiresAt).apply()}
 )}}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun App(load:()->Wallet,save:(Wallet)->Unit,loadGuest:()->Wallet,saveCache:(String,Wallet)->Unit,markPending:(String)->Unit,clearPending:(String)->Unit,loadPending:(String)->Boolean,clearGuest:()->Unit,account:()->Account?,store:(Account?)->Unit){
 val scope=rememberCoroutineScope();var acc by remember{mutableStateOf(account())};var guest by remember{mutableStateOf(false)};var w by remember{mutableStateOf(load())}
 var tab by remember{mutableIntStateOf(0)};var mode by remember{mutableStateOf(false)};var name by remember{mutableStateOf("")};var email by remember{mutableStateOf(acc?.email?:"")};var password by remember{mutableStateOf("")}
 var message by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)};var dialog by remember{mutableStateOf("")};var edit by remember{mutableStateOf<Tx?>(null)}
 var search by remember{mutableStateOf("")};var filter by remember{mutableStateOf("All")};var period by remember{mutableStateOf("Month")};var targetGoal by remember{mutableStateOf<Goal?>(null)}
 fun update(next:Wallet){
 w=next
 if(guest)save(next)
 val a=acc
 if(a!=null){
  saveCache(a.uid,next);markPending(a.uid)
  busy=true
  scope.launch{try{val fresh=refreshSession(a);if(fresh!=a){acc=fresh;store(fresh)};upload(fresh,next);clearPending(fresh.uid);message="Saved and synced."}catch(e:Exception){message="Saved on this device. Waiting to sync: "+(e.message?:"network unavailable")}finally{busy=false}}
 }
}
 LaunchedEffect(acc?.uid){
 val initial=acc
 if(initial!=null){
  busy=true
  scope.launch{
   try{
    val fresh=refreshSession(initial);acc=fresh;store(fresh)
    if(loadPending(fresh.uid)){upload(fresh,w);clearPending(fresh.uid);message="Offline changes synced."}
    else{w=download(fresh);saveCache(fresh.uid,w);message="Your account data is ready."}
   }catch(e:Exception){message="Using saved offline data. Sync will retry: "+(e.message?:"network unavailable")}
   finally{busy=false}
  }
 }
}
LaunchedEffect(acc?.uid){
 while(true){
  delay(30000)
  val a=acc ?: break
  if(loadPending(a.uid)){
   try{val fresh=refreshSession(a);acc=fresh;store(fresh);upload(fresh,w);clearPending(fresh.uid);message="Offline changes synced."}
   catch(_:Exception){message="Still offline. Your changes remain saved on this device."}
  }
 }
}
 if(acc==null&&!guest){Surface(Modifier.fillMaxSize(),color=bg){Column(Modifier.fillMaxWidth().padding(24.dp).padding(top=40.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){Text("MyFunds",color=green,fontSize=32.sp,fontWeight=FontWeight.ExtraBold);Text(if(mode)"Create your account" else "Welcome back",color=fg,fontSize=25.sp,fontWeight=FontWeight.Bold);Text("Your money, in one place.",color=muted)
 if(mode)OutlinedTextField(name,{name=it},label={Text("Full name")},modifier=Modifier.fillMaxWidth())
 OutlinedTextField(email,{email=it},label={Text("Email address")},modifier=Modifier.fillMaxWidth(),singleLine=true)
 OutlinedTextField(password,{password=it},label={Text("Password (at least 8 characters)")},visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),modifier=Modifier.fillMaxWidth(),singleLine=true)
 if(message.isNotBlank())Text(message,color=if(message.contains("failed",true)||message.contains("could not",true))red else green,fontSize=12.sp)
 Button(enabled=!busy,onClick={if(email.isBlank()||password.length<8||(mode&&name.isBlank()))message="Please complete all fields. Password must be at least 8 characters." else {busy=true;scope.launch{try{val wasGuest=guest
 val localGuest=if(wasGuest)w else Wallet()
 var a=authenticate(email.trim(),password,mode,name.trim())
 a=refreshSession(a)
 val remote=download(a)
 val combined=if(wasGuest)mergeWallet(remote,localGuest) else remote
 acc=a;store(a);guest=false;w=combined;saveCache(a.uid,combined)
 if(wasGuest){upload(a,combined);clearPending(a.uid);clearGuest();message=if(mode)"Guest data transferred to your new account." else "Guest data merged with your account."}
 else message="Signed in and loaded your account."}catch(e:Exception){message=e.message?:"Sign-in failed"}finally{busy=false}}}},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=green,contentColor=bg)){Text(if(busy)"Please wait…" else if(mode)"Create account" else "Sign in")}
 TextButton(onClick={mode=!mode;message=""}){Text(if(mode)"Already registered? Sign in" else "Create an account",color=green)}
 if(!mode)TextButton(onClick={if(email.isBlank())message="Enter your email first." else scope.launch{try{api("/auth/v1/recover","POST",body=JSONObject().put("email",email));message="If the account exists, a reset email has been sent."}catch(e:Exception){message=e.message?:"Could not send reset email"}}}){Text("Forgot password?",color=muted)}
 HorizontalDivider(color=muted.copy(alpha=.3f));OutlinedButton(onClick={w=loadGuest();guest=true;message="Guest mode: data is stored on this device."},modifier=Modifier.fillMaxWidth()){Text("Continue as guest",color=fg)};Text("Guest data stays on this device until you create an account.",color=muted,fontSize=12.sp)
 }};return}
 Scaffold(containerColor=bg,topBar={TopAppBar(title={Column{Text("MyFunds",color=fg,fontWeight=FontWeight.Bold);Text(if(guest)"Guest workspace" else acc?.name?:"Personal workspace",color=muted,fontSize=11.sp)}},actions={IconButton(onClick={tab=5}){Icon(Icons.Default.Settings,null,tint=green)}},colors=TopAppBarDefaults.topAppBarColors(containerColor=bg))},bottomBar={NavigationBar(containerColor=card){val labels=listOf("Home","Activity","Budgets","Savings","Reports");val icons=listOf(Icons.Default.Home,Icons.Default.ReceiptLong,Icons.Default.AccountBalanceWallet,Icons.Default.Savings,Icons.Default.Analytics);labels.forEachIndexed{i,l->NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Icon(icons[i],null)},label={Text(l,fontSize=10.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=green,selectedTextColor=green,indicatorColor=deep,unselectedIconColor=muted,unselectedTextColor=muted))}}}){pad->
 Column(Modifier.fillMaxSize().padding(pad).padding(horizontal=16.dp)){if(message.isNotBlank())Text(message,color=if(message.contains("failed",true)||message.contains("could not",true))red else green,fontSize=11.sp,modifier=Modifier.padding(top=5.dp))
 when(tab){
 0->Home(w,{dialog="tx"},{tab=1},{tab=2},{tab=3})
 1->Activity(w,search,{search=it},filter,{filter=it},{edit=it;dialog="tx"},{id->update(w.copy(tx=w.tx.filterNot{it.id==id}))},{dialog="tx"})
 2->Budgets(w,{dialog="budget"},{id->update(w.copy(budgets=w.budgets.filterNot{it.id==id}))})
 3->Savings(w,{dialog="goal"},{targetGoal=it;dialog="deposit"},{id->update(w.copy(goals=w.goals.filterNot{it.id==id}))})
 4->Reports(w,period,{period=it})
 else->Column(Modifier.fillMaxSize().padding(top=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){Text("Settings",color=fg,fontSize=25.sp,fontWeight=FontWeight.Bold);Panel("Account",if(guest)"Guest mode • this device only" else acc?.email?:"");if(guest)Button(onClick={guest=false;mode=true;tab=0;message="Sign up to sync your guest data. Guest copy remains saved on this device."}){Text("Create account")}else OutlinedButton(onClick={scope.launch{try{val fresh=refreshSession(acc!!);acc=fresh;store(fresh);upload(fresh,w);clearPending(fresh.uid);message="Synced successfully."}catch(e:Exception){message=e.message?:"Sync failed"}}}){Text("Sync now")};OutlinedButton(onClick={if(guest){guest=false;w=Wallet()}else{acc=null;store(null);w=Wallet()};tab=0}){Text(if(guest)"Exit guest mode" else "Sign out")};Text("Currency: Ghana cedi (GH₵)",color=muted)}
 }}
 }
 if(dialog=="tx")TxDialog(edit,{dialog="";edit=null},{t->update(w.copy(tx=if(edit==null)w.tx+t else w.tx.map{if(it.id==t.id)t else it}));dialog="";edit=null})
 if(dialog=="budget")BudgetDialog(w.budgets,{dialog=""},{b->update(w.copy(budgets=w.budgets.filterNot{it.category==b.category}+b));dialog=""})
 if(dialog=="goal")GoalDialog({dialog=""},{g->update(w.copy(goals=w.goals+g));dialog=""})
 if(dialog=="deposit"&&targetGoal!=null)DepositDialog(targetGoal!!,{dialog="";targetGoal=null},{v->update(w.copy(goals=w.goals.map{if(it.id==targetGoal!!.id)it.copy(saved=it.saved+v)else it}));dialog="";targetGoal=null})
}

@Composable private fun Panel(title:String,desc:String){Card(colors=CardDefaults.cardColors(containerColor=card),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text(title,color=fg,fontWeight=FontWeight.Bold);Text(desc,color=muted,fontSize=12.sp)}}}
@Composable private fun Heading(title:String,sub:String){Column(Modifier.padding(top=12.dp,bottom=8.dp)){Text(sub,color=muted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.2.sp);Text(title,color=fg,fontSize=19.sp,fontWeight=FontWeight.Bold)}}
@Composable private fun Home(w:Wallet,add:()->Unit,activity:()->Unit,budgets:()->Unit,savings:()->Unit){val inc=w.tx.filter{it.type=="income"}.sumOf{it.amount};val exp=w.tx.filter{it.type=="expense"}.sumOf{it.amount};LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(top=18.dp,bottom=20.dp)){item{Text("YOUR MONEY, IN ONE PLACE",color=muted,fontSize=10.sp);Text("Good day ✦",color=fg,fontSize=27.sp,fontWeight=FontWeight.Bold);Text("Here’s your financial overview.",color=muted,fontSize=12.sp)};item{Card(colors=CardDefaults.cardColors(containerColor=deep),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(20.dp)){Text("TOTAL BALANCE",color=muted,fontSize=10.sp);Text(cash(inc-exp),color=fg,fontSize=30.sp,fontWeight=FontWeight.Bold)}}};item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Metric("Income",cash(inc),green,Modifier.weight(1f));Metric("Expenses",cash(exp),red,Modifier.weight(1f))}};item{Button(onClick=add,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=green,contentColor=bg)){Icon(Icons.Default.Add,null);Text("Add transaction")}};item{Heading("Recent transactions","THE LATEST");if(w.tx.isEmpty())Panel("No transactions yet","Add income or expenses to see them here.")else w.tx.sortedByDescending{it.date}.take(4).forEach{TxRow(it)}};item{Heading("Budget limits","SPENDING PLAN");if(w.budgets.isEmpty())Panel("No budgets set","Create category limits to manage spending.")else w.budgets.take(3).forEach{BudgetRow(it,w.tx)};TextButton(onClick=budgets){Text("Manage budgets",color=green)}};item{Heading("Savings goals","YOUR NEXT MILESTONE");if(w.goals.isEmpty())Panel("No savings goals","Set a target and track your progress.")else w.goals.take(3).forEach{GoalRow(it)};TextButton(onClick=savings){Text("View savings goals",color=green)}};item{TextButton(onClick=activity){Text("View all activity →",color=green)}}}}
@Composable private fun Metric(t:String,v:String,c:Color,m:Modifier){Card(m,colors=CardDefaults.cardColors(containerColor=card)){Column(Modifier.padding(13.dp)){Text(t,color=muted,fontSize=11.sp);Text(v,color=c,fontSize=17.sp,fontWeight=FontWeight.Bold)}}}
@Composable private fun TxRow(t:Tx){Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(t.title,color=fg,fontWeight=FontWeight.SemiBold);Text(t.category+" • "+t.date,color=muted,fontSize=11.sp)};Text((if(t.type=="income")"+" else "−")+cash(t.amount),color=if(t.type=="income")green else red,fontWeight=FontWeight.Bold)}}
@Composable private fun BudgetRow(b:Budget,tx:List<Tx>){val spent=tx.filter{it.type=="expense"&&it.category==b.category&&it.date.startsWith(YearMonth.now().toString())}.sumOf{it.amount};val p=(spent/b.limit).coerceIn(0.0,1.0).toFloat();Column(Modifier.fillMaxWidth().padding(vertical=6.dp)){Row{Text(b.category,color=fg,modifier=Modifier.weight(1f));Text(cash(spent)+" / "+cash(b.limit),color=muted,fontSize=11.sp)};LinearProgressIndicator(progress={p},modifier=Modifier.fillMaxWidth().padding(top=6.dp),color=if(spent>b.limit)red else green,trackColor=deep)}}
@Composable private fun GoalRow(g:Goal){val p=(g.saved/g.target).coerceIn(0.0,1.0).toFloat();Column(Modifier.fillMaxWidth().padding(vertical=6.dp)){Row{Text(g.name,color=fg,modifier=Modifier.weight(1f));Text((p*100).toInt().toString()+"%",color=green)};LinearProgressIndicator(progress={p},modifier=Modifier.fillMaxWidth().padding(vertical=6.dp),color=green,trackColor=deep);Text(cash(g.saved)+" of "+cash(g.target),color=muted,fontSize=11.sp)}}
@Composable private fun Activity(w:Wallet,q:String,setQ:(String)->Unit,f:String,setF:(String)->Unit,edit:(Tx)->Unit,del:(String)->Unit,add:()->Unit){Column(Modifier.fillMaxSize().padding(top=14.dp)){Text("Transactions",color=fg,fontSize=25.sp,fontWeight=FontWeight.Bold);OutlinedTextField(q,setQ,modifier=Modifier.fillMaxWidth(),label={Text("Search transactions")},singleLine=true);Row{listOf("All","income","expense").forEach{FilterChip(selected=f==it,onClick={setF(it)},label={Text(it.replaceFirstChar{c->c.uppercase()})})}};val list=w.tx.filter{(f=="All"||it.type==f)&&listOf(it.title,it.category,it.date).any{v->v.contains(q,true)}}.sortedByDescending{it.date};if(list.isEmpty())Panel("No matching transactions","Try a different search or add a transaction.")else LazyColumn{items(list,key={it.id}){t->Card(Modifier.fillMaxWidth().padding(vertical=4.dp),colors=CardDefaults.cardColors(containerColor=card)){Column(Modifier.padding(12.dp)){TxRow(t);Row{TextButton(onClick={edit(t)}){Text("Edit",color=green)};TextButton(onClick={del(t.id)}){Text("Delete",color=red)}}}}}};Button(onClick=add,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=green,contentColor=bg)){Text("+ Add transaction")}}}
@Composable private fun Budgets(w:Wallet,add:()->Unit,del:(String)->Unit){Column(Modifier.fillMaxSize().padding(top=16.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text("Budgets",color=fg,fontSize=25.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));TextButton(onClick=add){Text("+ New",color=green)}};if(w.budgets.isEmpty())Panel("No budgets yet","Set monthly limits for your spending categories.")else LazyColumn{items(w.budgets,key={it.id}){b->Card(Modifier.fillMaxWidth().padding(vertical=4.dp),colors=CardDefaults.cardColors(containerColor=card)){Column(Modifier.padding(14.dp)){BudgetRow(b,w.tx);TextButton(onClick={del(b.id)}){Text("Remove",color=red)}}}}}}}
@Composable private fun Savings(w:Wallet,add:()->Unit,deposit:(Goal)->Unit,del:(String)->Unit){Column(Modifier.fillMaxSize().padding(top=16.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text("Savings goals",color=fg,fontSize=24.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));TextButton(onClick=add){Text("+ New",color=green)}};if(w.goals.isEmpty())Panel("Start saving towards something","Create a goal and add contributions as you save.")else LazyColumn{items(w.goals,key={it.id}){g->Card(Modifier.fillMaxWidth().padding(vertical=4.dp),colors=CardDefaults.cardColors(containerColor=card)){Column(Modifier.padding(14.dp)){GoalRow(g);Row{TextButton(onClick={deposit(g)}){Text("Add money",color=green)};TextButton(onClick={del(g.id)}){Text("Delete",color=red)}}}}}}}}
@Composable private fun Reports(w:Wallet,period:String,set:(String)->Unit){val now=LocalDate.now();val tx=w.tx.filter{it.type=="expense"&&when(period){"Week"->runCatching{LocalDate.parse(it.date).isAfter(now.minusDays(7))}.getOrDefault(false);"Year"->it.date.startsWith(now.year.toString());else->it.date.startsWith(YearMonth.now().toString())}};val total=tx.sumOf{it.amount};val groups=tx.groupBy{it.category}.mapValues{it.value.sumOf{v->v.amount}}.toList().sortedByDescending{it.second};Column(Modifier.fillMaxSize().padding(top=16.dp)){Text("Reports",color=fg,fontSize=25.sp,fontWeight=FontWeight.Bold);Row{listOf("Week","Month","Year").forEach{FilterChip(selected=period==it,onClick={set(it)},label={Text(it)})}};Panel("Total spending",cash(total));Heading("Spending by category","BREAKDOWN");if(groups.isEmpty())Panel("No expenses in this period","Add expenses to see your report.")else LazyColumn{items(groups){(cat,amount)->Column(Modifier.padding(vertical=7.dp)){Row{Text(cat,color=fg,modifier=Modifier.weight(1f));Text(cash(amount),color=red)};LinearProgressIndicator(progress={(amount/total).toFloat()},modifier=Modifier.fillMaxWidth(),color=green,trackColor=card)}}}}}

@Composable private fun Category(value:String,on:(String)->Unit){var expanded by remember{mutableStateOf(false)};Box{OutlinedButton(onClick={expanded=true}){Text(value,color=fg)};DropdownMenu(expanded,{expanded=false}){cats.forEach{DropdownMenuItem(text={Text(it)},onClick={expanded=false;on(it)})}}}}
@Composable private fun TxDialog(old:Tx?,close:()->Unit,save:(Tx)->Unit){var title by remember{mutableStateOf(old?.title?:"")};var amount by remember{mutableStateOf(old?.amount?.toString()?:"")};var type by remember{mutableStateOf(old?.type?:"expense")};var cat by remember{mutableStateOf(old?.category?:cats.first())};var date by remember{mutableStateOf(old?.date?:LocalDate.now().toString())};AlertDialog(onDismissRequest=close,containerColor=card,title={Text(if(old==null)"Add transaction" else "Edit transaction",color=fg)},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){Row{FilterChip(type=="expense",{type="expense"},{Text("Expense")});FilterChip(type=="income",{type="income"},{Text("Income")})};OutlinedTextField(title,{title=it},label={Text("Description")});OutlinedTextField(amount,{amount=it},label={Text("Amount (GH₵)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal));Category(cat,{cat=it});OutlinedTextField(date,{date=it},label={Text("Date YYYY-MM-DD")})}},confirmButton={TextButton(onClick={val v=amount.toDoubleOrNull();if(title.isNotBlank()&&v!=null&&v>0)save(Tx(old?.id?:UUID.randomUUID().toString(),title.trim(),v,type,cat,date))}){Text("Save",color=green)}},dismissButton={TextButton(onClick=close){Text("Cancel",color=muted)}})}
@Composable private fun BudgetDialog(old:List<Budget>,close:()->Unit,save:(Budget)->Unit){var cat by remember{mutableStateOf(cats.first())};var limit by remember{mutableStateOf("")};AlertDialog(onDismissRequest=close,containerColor=card,title={Text("Create budget",color=fg)},text={Column{Category(cat,{cat=it});OutlinedTextField(limit,{limit=it},label={Text("Monthly limit GH₵")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))}},confirmButton={TextButton(onClick={limit.toDoubleOrNull()?.takeIf{it>0}?.let{save(Budget(old.firstOrNull{b->b.category==cat}?.id?:UUID.randomUUID().toString(),cat,it))}}){Text("Save",color=green)}},dismissButton={TextButton(onClick=close){Text("Cancel",color=muted)}})}
@Composable private fun GoalDialog(close:()->Unit,save:(Goal)->Unit){var name by remember{mutableStateOf("")};var target by remember{mutableStateOf("")};AlertDialog(onDismissRequest=close,containerColor=card,title={Text("New savings goal",color=fg)},text={Column{OutlinedTextField(name,{name=it},label={Text("Goal name")});OutlinedTextField(target,{target=it},label={Text("Target GH₵")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))}},confirmButton={TextButton(onClick={target.toDoubleOrNull()?.takeIf{it>0}?.let{if(name.isNotBlank())save(Goal(name=name.trim(),target=it))}}){Text("Create",color=green)}},dismissButton={TextButton(onClick=close){Text("Cancel",color=muted)}})}
@Composable private fun DepositDialog(goal:Goal,close:()->Unit,save:(Double)->Unit){var amount by remember{mutableStateOf("")};AlertDialog(onDismissRequest=close,containerColor=card,title={Text("Add to "+goal.name,color=fg)},text={OutlinedTextField(amount,{amount=it},label={Text("Amount GH₵")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))},confirmButton={TextButton(onClick={amount.toDoubleOrNull()?.takeIf{it>0}?.let(save)}){Text("Add",color=green)}},dismissButton={TextButton(onClick=close){Text("Cancel",color=muted)}})}
