package com.example.data

import com.example.model.AppLanguage
import com.example.model.RoleplayScenario
import com.example.model.StarterPrompt
import com.example.model.TalkStyle

object ScenarioCatalog {

    fun starterPrompts(language: AppLanguage): List<StarterPrompt> = when (language) {
        AppLanguage.HINGLISH -> listOf(
            StarterPrompt(
                id = "start_new_person",
                title = "Naye insaan se baat",
                subtitle = "Natural first impression & icebreaker",
                prompt = "Kisi naye insaan se pehli baar confidence aur smile ke sath baat kaise shuru karu? 3 natural lines batao.",
                style = TalkStyle.FRIENDLY
            ),
            StarterPrompt(
                id = "start_calm_anger",
                title = "Gussa shaant karo",
                subtitle = "Handle an upset person gently",
                prompt = "Mera dost mujhse naaraz hai. Main use pyar aur izzat se kaise manau bina jhagda badhaye?",
                style = TalkStyle.CALM
            ),
            StarterPrompt(
                id = "start_boss_leave",
                title = "Boss se chhutti / madad",
                subtitle = "Polite & professional request",
                prompt = "Apne manager se 2 din ki chhutti politely aur professionally maangne ka best message likh do.",
                style = TalkStyle.PROFESSIONAL
            ),
            StarterPrompt(
                id = "start_say_no",
                title = "Pyaar se 'Naa' bolna",
                subtitle = "Refuse without hurting feelings",
                prompt = "Kisi ko bina bura lagwaye politely 'naa' kaise bolu jab main unki help nahi kar sakta?",
                style = TalkStyle.RESPECTFUL
            )
        )

        AppLanguage.HINDI -> listOf(
            StarterPrompt(
                id = "start_new_person",
                title = "नए व्यक्ति से बातचीत",
                subtitle = "आत्मविश्वास से शुरुआत करें",
                prompt = "किसी नए व्यक्ति से पहली बार विनम्रता और आत्मविश्वास से बात कैसे शुरू करूँ? 3 सहज वाक्य बताएं।",
                style = TalkStyle.FRIENDLY
            ),
            StarterPrompt(
                id = "start_calm_anger",
                title = "नाराज़गी दूर करें",
                subtitle = "शांत और प्रेमपूर्ण संवाद",
                prompt = "मेरा मित्र मुझसे नाराज़ है। बिना बहस बढ़ाए उसे सम्मान और प्यार से कैसे मनाऊँ?",
                style = TalkStyle.CALM
            ),
            StarterPrompt(
                id = "start_boss_leave",
                title = "ऑफिस से छुट्टी",
                subtitle = "सभ्य और प्रोफेशनल संदेश",
                prompt = "अपने मैनेजर से 2 दिन की छुट्टी के लिए एक विनम्र और प्रोफेशनल संदेश लिख दीजिए।",
                style = TalkStyle.PROFESSIONAL
            ),
            StarterPrompt(
                id = "start_say_no",
                title = "विनम्रता से मना करना",
                subtitle = "दिल दुखाए बिना 'ना' कहें",
                prompt = "जब मैं किसी की मदद न कर पाऊँ, तो बिना बुरा लगवाए विनम्रता से मना कैसे करूँ?",
                style = TalkStyle.RESPECTFUL
            )
        )

        AppLanguage.ENGLISH -> listOf(
            StarterPrompt(
                id = "start_new_person",
                title = "Break the ice",
                subtitle = "Start a warm first conversation",
                prompt = "How can I start a warm, confident conversation with someone I just met? Give me 3 natural openers.",
                style = TalkStyle.FRIENDLY
            ),
            StarterPrompt(
                id = "start_calm_anger",
                title = "Calm a disagreement",
                subtitle = "De-escalate tension respectfully",
                prompt = "Someone close to me is upset with me. How can I reply calmly and empathetically to heal the mood?",
                style = TalkStyle.CALM
            ),
            StarterPrompt(
                id = "start_boss_leave",
                title = "Request time off",
                subtitle = "Clear & diplomatic office tone",
                prompt = "Help me write a respectful, concise message to my manager asking for 2 days of personal leave.",
                style = TalkStyle.PROFESSIONAL
            ),
            StarterPrompt(
                id = "start_say_no",
                title = "Say 'no' kindly",
                subtitle = "Set boundaries without guilt",
                prompt = "Give me a few kind, respectful ways to decline a request without hurting the other person's feelings.",
                style = TalkStyle.RESPECTFUL
            )
        )
    }

    val roleplayScenarios: List<RoleplayScenario> = listOf(
        RoleplayScenario(
            id = "rp_new_friend",
            title = "Meeting Someone New",
            subtitle = "Overcome hesitation & spark warm small talk",
            personaRole = "A friendly person named Aarav sitting next to you at a community tech meetup",
            situation = "You are meeting for the first time and want to have an easy, memorable conversation.",
            difficulty = "Easy",
            openingLineHinglish = "Hi! Pehli baar aaye ho is meetup mein? Kaafi accha mahol lag raha hai na?",
            openingLineHindi = "नमस्ते! क्या आप भी इस कार्यक्रम में पहली बार आए हैं? माहौल काफी अच्छा लग रहा है न?",
            openingLineEnglish = "Hey! Is this your first time at this event? Pretty cool energy here, right?",
            accentIndex = 0
        ),
        RoleplayScenario(
            id = "rp_resolve_fight",
            title = "Calming an Upset Friend",
            subtitle = "Apologize sincerely & rebuild trust",
            personaRole = "Your close friend Meera who feels hurt because you forgot an important plan yesterday",
            situation = "She is hurt and slightly frustrated. Respond warmly so she feels heard.",
            difficulty = "Medium",
            openingLineHinglish = "Honestly, mujhe kal bahut bura laga. Main wait karti rahi aur tumne ek call bhi nahi kiya.",
            openingLineHindi = "सच कहूँ तो कल मुझे बहुत बुरा लगा। मैं इंतज़ार करती रही और आपने एक संदेश भी नहीं भेजा।",
            openingLineEnglish = "Honestly, I felt pretty hurt yesterday. I kept waiting and didn't even get a quick message from you.",
            accentIndex = 2
        ),
        RoleplayScenario(
            id = "rp_job_interview",
            title = "Job Interview Intro",
            subtitle = "Sound confident, clear, and approachable",
            personaRole = "Rohan, a polite hiring manager interviewing you for a team role",
            situation = "Answer smoothly with confidence without sounding robotic.",
            difficulty = "Medium",
            openingLineHinglish = "Welcome! Baithiye. Sabse pehle apne baare mein thoda bataiye — aur aap is role ke liye excited kyu hain?",
            openingLineHindi = "स्वागत है! कृपया बैठिए। सबसे पहले अपने बारे में थोड़ा बताइए और आप इस भूमिका में क्यों रुचि रखते हैं?",
            openingLineEnglish = "Welcome in! To kick things off, tell me a bit about yourself and what excites you about this role.",
            accentIndex = 1
        ),
        RoleplayScenario(
            id = "rp_boss_leave",
            title = "Asking Boss for Leave",
            subtitle = "Be respectful, proactive & clear",
            personaRole = "Your busy team lead Priya during a hectic work week",
            situation = "You need two days off next week for a family event while assuring your work stays on track.",
            difficulty = "Medium",
            openingLineHinglish = "Haan bolo, next week ka sprint thoda tight chal raha hai — kya baat karni thi?",
            openingLineHindi = "जी बताइए, अगले सप्ताह काम का दबाव थोड़ा ज़्यादा है — आपको किस विषय में बात करनी थी?",
            openingLineEnglish = "Sure, go ahead — next week is quite packed for the team. What did you want to discuss?",
            accentIndex = 0
        ),
        RoleplayScenario(
            id = "rp_client_call",
            title = "Handling an Unhappy Client",
            subtitle = "Stay composed & turn tension into loyalty",
            personaRole = "Mr. Verma, a customer disappointed because his order arrived two days late",
            situation = "Listen empathetically, keep calm, and offer a reassuring solution.",
            difficulty = "Pro",
            openingLineHinglish = "Dekhiye, maine urgent mangwaya tha aur do din late aaya. Aap log time ka dhyaan kyu nahi rakhte?",
            openingLineHindi = "देखिए, मैंने यह ज़रूरी काम से मँगवाया था और दो दिन देरी से मिला। आप समय का ध्यान क्यों नहीं रखते?",
            openingLineEnglish = "Look, I ordered this urgently and it arrived two days late. Why wasn't I updated about the delay?",
            accentIndex = 2
        )
    )
}
