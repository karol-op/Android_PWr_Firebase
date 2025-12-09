package com.example.listazakupow

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.delay

//wyglad danych w bazie
data class ShoppingItem(
    val id: String = "",
    val name: String = "",
    val timestamp: Long = 0
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            //start apki
            MaterialTheme {
                //zmienna czy pokazac splash
                var showSplash by remember { mutableStateOf(true) }

                //timer na 2 sekundy
                LaunchedEffect(Unit) {
                    delay(2000)
                    showSplash = false
                }

                if (showSplash) {
                    SplashScreen()
                } else {
                    ShoppingListScreen()
                }
            }
        }
    }
}

//nowy ekran ladowania
@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.ShoppingCart,
                contentDescription = "logo",
                tint = Color.White,
                modifier = Modifier.size(100.dp)
            )
            Text(
                text = "lista zakupow",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            Text("ladowanie...", color = Color.White)
        }
    }
}

@Composable
fun ShoppingListScreen() {
    //zmienna na to co wpisujesz
    var textInput by remember { mutableStateOf("") }

    //lista zakupow ktora sama sie odswieza
    val shoppingList = remember { mutableStateListOf<ShoppingItem>() }

    //polaczenie z baza
    val db = FirebaseFirestore.getInstance()

    //odbieranie danych
    LaunchedEffect(Unit) {
        db.collection("zakupy")
            .orderBy("timestamp", Query.Direction.ASCENDING) //sortowanie od najstarszych
            .addSnapshotListener { snapshots, e ->
                //jak blad to elo
                if (e != null) {
                    return@addSnapshotListener
                }

                //jak sa dane to dzialamy
                if (snapshots != null) {
                    shoppingList.clear() //czysci stara liste zeby nie dublowac
                    for (document in snapshots) {
                        //zamiana jsona na obiekt
                        val item = ShoppingItem(
                            id = document.id,
                            name = document.getString("name") ?: "",
                            timestamp = document.getLong("timestamp") ?: 0
                        )
                        shoppingList.add(item) //dodaje na ekran
                    }
                }
            }
    }

    //glowny wyglad
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            //dolny pasek
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .imePadding(), //zeby klawiatura nie zaslaniala
                verticalAlignment = Alignment.CenterVertically
            ) {
                //pole do wpisywania
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text("co kupic?") },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                //przycisk wyslij
                Button(onClick = {
                    if (textInput.isNotBlank()) {
                        //pakuje dane do wyslania
                        val newItem = hashMapOf(
                            "name" to textInput,
                            "timestamp" to System.currentTimeMillis()
                        )

                        //wysyla do chmury
                        db.collection("zakupy").add(newItem)
                        textInput = "" //czysci pole
                    }
                }) {
                    Icon(imageVector = Icons.Default.Send, contentDescription = "wyslij")
                }
            }
        }
    ) { innerPadding ->
        //lista elementow
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            Text(
                text = "Wspólna lista zakupow",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(16.dp)
            )


            LazyColumn {
                items(shoppingList) { item ->
                    ShoppingItemRow(item = item, onDelete = {
                        //usuwa z bazy po id
                        db.collection("zakupy").document(item.id).delete()
                    })
                }
            }
        }
    }
}

@Composable
fun ShoppingItemRow(item: ShoppingItem, onDelete: () -> Unit) {
    //karta z cieniem
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        //uklad poziomy
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge
            )

            //kosz na smieci
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "usun",
                    tint = Color.Gray
                )
            }
        }
    }
}