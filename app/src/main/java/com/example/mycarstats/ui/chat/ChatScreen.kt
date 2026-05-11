package com.example.mycarstats.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycarstats.data.can.ChatMessage
import com.example.mycarstats.data.can.MessageSender
import com.example.mycarstats.ui.theme.BrightGreen
import com.example.mycarstats.ui.theme.BrightGreen
import com.example.mycarstats.ui.theme.ElectricBlue
import com.example.mycarstats.ui.theme.PitchBlack

@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack)
            .padding(16.dp)
    ) {
        // Chat History
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(uiState.messages) { message ->
                ChatBubble(
                    message = message,
                    onApplySuggestion = { viewModel.applySuggestion(it) }
                )
            }
            if (uiState.isTyping) {
                item {
                    Text(
                        "AI is thinking...",
                        color = ElectricBlue,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Input Area
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask about your car...") },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.DarkGray.copy(alpha = 0.3f),
                    unfocusedContainerColor = Color.DarkGray.copy(alpha = 0.3f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        viewModel.sendMessage(inputText)
                        inputText = ""
                    }
                },
                enabled = !uiState.isTyping
            ) {
                Icon(Icons.Rounded.Send, contentDescription = "Send", tint = ElectricBlue)
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage, onApplySuggestion: (com.example.mycarstats.data.can.AnalysisResult) -> Unit) {
    val isUser = message.sender == MessageSender.USER
    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    val bgColor = if (isUser) ElectricBlue.copy(alpha = 0.2f) else Color.DarkGray.copy(alpha = 0.5f)
    val textColor = if (isUser) ElectricBlue else Color.White

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(containerColor = bgColor),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = message.text,
                color = textColor,
                fontSize = 14.sp,
                modifier = Modifier.padding(12.dp)
            )
        }
        
        if (message.suggestion != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = { onApplySuggestion(message.suggestion) },
                colors = ButtonDefaults.buttonColors(containerColor = BrightGreen.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.AddChart, contentDescription = null, modifier = Modifier.size(14.dp), tint = PitchBlack)
                Spacer(modifier = Modifier.width(6.dp))
                Text("ADD SIGNAL: ${message.suggestion.id}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PitchBlack)
            }
        }
    }
}
