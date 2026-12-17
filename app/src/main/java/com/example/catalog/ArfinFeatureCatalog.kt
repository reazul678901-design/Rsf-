package com.example.catalog

data class ArfinToolCategory(
    val id: String,
    val title: String,
    val subtitle: String
)

data class ArfinToolItem(
    val id: String,
    val title: String,
    val categoryId: String,
    val description: String,
    val targetRoute: String? = null,
    val directActionKey: String? = null,
    val inputHint: String = "Enter topic, text, or details...",
    val promptTemplate: String = "",
    val requiresWebSearch: Boolean = false
)

object ArfinFeatureCatalog {

    val categories: List<ArfinToolCategory> = listOf(
        ArfinToolCategory("voice_audio", "Voice & Audio", "Two-way voice, cloning, ambient audio & speech"),
        ArfinToolCategory("phone_control", "Phone & Hardware", "Device actions, apps, calls, settings & sensors"),
        ArfinToolCategory("writing_copy", "Writing & Content", "Essays, stories, emails, scripts & polishing"),
        ArfinToolCategory("study_science", "Study & Science", "Math, physics, exams, flashcards & whiteboard"),
        ArfinToolCategory("coding_dev", "Coding & Terminal", "Websites, debugging, terminal, hashes & DevOps"),
        ArfinToolCategory("markets_finance", "Markets & Finance", "Live FX/crypto, EMI, SIP, business & pitch"),
        ArfinToolCategory("marketing_seo", "Marketing & SEO", "Ads, hooks, SEO tags, funnels & brand copy"),
        ArfinToolCategory("docs_office", "Documents & Office", "PDF, DOCX, XLSX, PPTX, resumes & reports"),
        ArfinToolCategory("vision_photos", "Vision & Photos", "Camera AI, Meri Photos, OCR & image creator"),
        ArfinToolCategory("productivity_career", "Productivity & Career", "Journal, routines, interviews, tasks & OKRs"),
        ArfinToolCategory("health_lifestyle", "Health & Daily Life", "Fitness, nutrition, recipes, yoga & sleep"),
        ArfinToolCategory("translate_games", "Translate, Travel & Games", "BN/HI/EN translation, itineraries & mini-games")
    )

    private fun aiTool(
        id: String,
        title: String,
        cat: String,
        desc: String,
        hint: String,
        prompt: String,
        web: Boolean = false
    ) = ArfinToolItem(
        id = id,
        title = title,
        categoryId = cat,
        description = desc,
        inputHint = hint,
        promptTemplate = prompt,
        requiresWebSearch = web
    )

    private fun routeTool(
        id: String,
        title: String,
        cat: String,
        desc: String,
        route: String
    ) = ArfinToolItem(
        id = id,
        title = title,
        categoryId = cat,
        description = desc,
        targetRoute = route
    )

    private fun hardwareTool(
        id: String,
        title: String,
        cat: String,
        desc: String,
        actionKey: String
    ) = ArfinToolItem(
        id = id,
        title = title,
        categoryId = cat,
        description = desc,
        directActionKey = actionKey
    )

    val allTools: List<ArfinToolItem> by lazy {
        voiceAudioTools +
            phoneControlTools +
            writingCopyTools +
            studyScienceTools +
            codingDevTools +
            marketsFinanceTools +
            marketingSeoTools +
            docsOfficeTools +
            visionPhotosTools +
            productivityCareerTools +
            healthLifestyleTools +
            translateGamesTools
    }

    // 1. Voice & Audio (30 tools)
    private val voiceAudioTools = listOf(
        routeTool("va_live_voice", "Real-Time Two-Way Voice", "voice_audio", "Hands-free continuous conversation with ARFIN", "voice"),
        routeTool("va_voice_clone", "Voice Add Studio", "voice_audio", "Record or upload any voice sample & add", "voice_clone"),
        routeTool("va_music_gaane", "Gaane & Ambient Focus", "voice_audio", "Synthesized rain, brown noise, 40Hz binaural & music search", "music"),
        routeTool("va_voice_settings", "Speech Pitch & Speed Tuner", "voice_audio", "Customize voice rate, pitch, volume & engine", "settings"),
        routeTool("va_voice_guardian", "Voice Guardian Lock", "voice_audio", "Vocal verification & PIN guard for sensitive tasks", "security"),
        aiTool("va_podcast_script", "Podcast Episode Scripter", "voice_audio", "Write structured host/guest podcast dialogue", "Episode topic & duration...", "Write a complete, engaging podcast script with intro, 3 talking segments, and outro on: {input}"),
        aiTool("va_youtube_voiceover", "YouTube Voiceover Script", "voice_audio", "Natural spoken narration paced for video", "Video topic & length...", "Write a punchy, natural spoken-word voiceover script with pause cues for: {input}"),
        aiTool("va_radio_jingle", "Radio & Ad Jingle Writer", "voice_audio", "Short rhythmic audio commercial script", "Brand/product name...", "Write 3 catchy 15-second audio/radio ad voiceover scripts for: {input}"),
        aiTool("va_pronunciation", "Pronunciation & Phonetics Coach", "voice_audio", "Break down hard words with phonetic guide", "Word or sentence to pronounce...", "Provide a clear syllable-by-syllable pronunciation guide, IPA, and spoken tips for: {input}"),
        aiTool("va_bengali_elocution", "Bengali Recitation (Abritti) Coach", "voice_audio", "Expression, pause & stress guide for Bangla poetry", "Poem or prose lines...", "Provide rhythm, pause marks (/), and vocal expression coaching for this Bengali piece: {input}"),
        aiTool("va_english_fluency", "Spoken English Practice Partner", "voice_audio", "Natural daily dialogue + corrections", "Situation (e.g. airport, office)...", "Act as a friendly spoken English coach. Create a natural roleplay and 5 upgraded phrases for: {input}"),
        aiTool("va_hindi_fluency", "Spoken Hindi Conversation Prep", "voice_audio", "Polite & natural Hindi conversational scripts", "Conversation topic...", "Create a practical Hindi conversation practice dialogue with pronunciation notes for: {input}"),
        aiTool("va_tongue_twister", "Vocal Warmup & Tongue Twisters", "voice_audio", "Generate articulation drills for clear speech", "Language or sound focus...", "Generate 6 progressive vocal warmup exercises and tongue twisters focusing on: {input}"),
        aiTool("va_debate_sparring", "Live Debate Sparring Coach", "voice_audio", "Sharpen arguments and rebuttals aloud", "Debate motion...", "Present the strongest 3 arguments FOR, 3 counter-arguments AGAINST, and sharp rebuttals for: {input}"),
        aiTool("va_audiobook_adapt", "Story to Audiobook Adapter", "voice_audio", "Add pacing, tone & SFX cues to text", "Paste short story paragraph...", "Adapt this text for expressive audiobook narration with tone and pacing tags: {input}"),
        aiTool("va_speech_intro", "Stage & Mic Welcome Speech", "voice_audio", "Confident opening for events & seminars", "Event name & audience...", "Write a warm, confident 2-minute stage welcome speech for: {input}"),
        aiTool("va_toast_speech", "Wedding & Party Toast Writer", "voice_audio", "Heartfelt and witty celebration speech", "Who is celebrating & relation...", "Write a memorable, heartfelt toast speech for: {input}"),
        aiTool("va_eulogy_helper", "Respectful Tribute Speech", "voice_audio", "Dignified remembrance remarks", "Memories & person details...", "Write a gentle, respectful remembrance tribute based on: {input}"),
        aiTool("va_ivr_prompts", "IVR & Voicemail Greeting Maker", "voice_audio", "Polite phone greeting & menu prompts", "Business/personal name...", "Write 3 crisp voicemail / IVR phone greeting scripts for: {input}"),
        aiTool("va_guided_meditation", "Guided Breath & Calm Script", "voice_audio", "Soothing voice-led relaxation session", "Stress area or duration...", "Write a calm 5-minute guided breathing and mindfulness script (suitable to read aloud) for: {input}"),
        aiTool("va_bedtime_story", "Bedtime Story Narrator", "voice_audio", "Gentle soothing tale ready for Read Aloud", "Character or theme...", "Write a warm, calming bedtime story with soft imagery about: {input}"),
        aiTool("va_asmr_script", "Soft Focus Narration Script", "voice_audio", "Calm descriptive audio visualization", "Setting (rainy cabin, library)...", "Write a slow, sensory-rich calming narrative set in: {input}"),
        aiTool("va_song_lyrics", "Original Song Lyrics Composer", "voice_audio", "Verse, pre-chorus, chorus & bridge", "Mood, genre & theme...", "Write original song lyrics with verse, chorus, and bridge plus suggested tempo for: {input}"),
        aiTool("va_rap_bars", "Rhythm & Rhyme Rap Bars", "voice_audio", "Multisyllabic flow & punchlines", "Theme or beat vibe...", "Write 16 crisp rap bars with internal rhyme schemes and punchlines about: {input}"),
        aiTool("va_chord_progression", "Guitar & Piano Chords Helper", "voice_audio", "Suggest chord progressions & strumming", "Mood or key (e.g. Am sad)...", "Suggest 3 evocative chord progressions with strumming/arpeggio patterns for: {input}"),
        aiTool("va_meeting_voice_summary", "Voice Note to Clean Summary", "voice_audio", "Turn messy spoken transcript into action items", "Paste raw voice transcript...", "Clean up this raw spoken transcript into clear summary bullets and action items: {input}"),
        aiTool("va_interview_vocal", "Vocal Confidence & Pacing Tips", "voice_audio", "Reduce filler words & improve tone", "Upcoming talk or interview...", "Give a pre-talk vocal confidence checklist and filler-word elimination drills for: {input}"),
        aiTool("va_kid_rhyme", "Children's Sing-Along Rhyme", "voice_audio", "Playful educational rhyme for kids", "Topic (animals, numbers, colors)...", "Write a cheerful, rhythmic children's rhyme teaching: {input}"),
        aiTool("va_drama_monologue", "Acting Audition Monologue", "voice_audio", "Dramatic or comedic character piece", "Character & emotion...", "Write a powerful 60-second acting monologue with stage directions for: {input}"),
        aiTool("va_news_bulletin", "60-Second Spoken News Anchor", "voice_audio", "Broadcast-ready concise briefing script", "Topics to cover...", "Write a crisp 60-second broadcast news anchor script covering live developments on: {input}", web = true)
    )

    // 2. Phone & Hardware Control (30 tools)
    private val phoneControlTools = listOf(
        routeTool("pc_hub", "Full Phone & App Hub", "phone_control", "Launch apps, call, SMS, WhatsApp, brightness & volume", "phone_control"),
        hardwareTool("pc_torch_on", "Turn Flashlight ON", "phone_control", "Enable device camera torch immediately", "torch_on"),
        hardwareTool("pc_torch_off", "Turn Flashlight OFF", "phone_control", "Disable device camera torch immediately", "torch_off"),
        hardwareTool("pc_vol_up", "Increase Media Volume", "phone_control", "Step up device media volume", "vol_up"),
        hardwareTool("pc_vol_down", "Decrease Media Volume", "phone_control", "Step down device media volume", "vol_down"),
        hardwareTool("pc_vol_mute", "Mute Media Audio", "phone_control", "Silence media stream quickly", "vol_mute"),
        hardwareTool("pc_media_play", "Play / Pause Media", "phone_control", "Send hardware media play/pause key", "media_play_pause"),
        hardwareTool("pc_media_next", "Next Media Track", "phone_control", "Skip to next song or video", "media_next"),
        hardwareTool("pc_media_prev", "Previous Media Track", "phone_control", "Jump back to previous track", "media_prev"),
        hardwareTool("pc_wifi_settings", "Open Wi-Fi Settings", "phone_control", "Jump directly to system Wi-Fi panel", "open_wifi"),
        hardwareTool("pc_bt_settings", "Open Bluetooth Settings", "phone_control", "Manage paired audio & accessories", "open_bluetooth"),
        hardwareTool("pc_sound_settings", "Open Sound & Vibration", "phone_control", "Adjust ringtone, DND & haptic controls", "open_sound"),
        hardwareTool("pc_display_settings", "Open Display Settings", "phone_control", "Brightness, dark mode & refresh rate", "open_display"),
        hardwareTool("pc_battery_settings", "Open Battery & Power", "phone_control", "Check battery drain & saver options", "open_battery"),
        hardwareTool("pc_location_settings", "Open Location Settings", "phone_control", "GPS & app location permissions", "open_location"),
        hardwareTool("pc_a11y_settings", "Open Accessibility Settings", "phone_control", "Enable ARFIN screen reader & tap automation", "open_accessibility"),
        hardwareTool("pc_notif_settings", "Open Notification Access", "phone_control", "Enable notification summary & reply bridge", "open_notif_listener"),
        hardwareTool("pc_write_settings", "Grant Brightness Control", "phone_control", "Authorize direct system brightness slider", "open_write_settings"),
        hardwareTool("pc_dev_settings", "Open Developer Options", "phone_control", "USB debugging & animation scales", "open_dev"),
        hardwareTool("pc_wallpaper_picker", "Set ARFIN Live Wallpaper", "phone_control", "Apply ARFIN futuristic HUD live wallpaper", "live_wallpaper"),
        hardwareTool("pc_screen_read", "Read Active Screen UI", "phone_control", "Inspect visible text via ARFIN Accessibility", "a11y_read"),
        hardwareTool("pc_screen_scroll_down", "Accessibility Scroll Down", "phone_control", "Hands-free scroll down current app", "a11y_scroll_down"),
        hardwareTool("pc_screen_scroll_up", "Accessibility Scroll Up", "phone_control", "Hands-free scroll up current app", "a11y_scroll_up"),
        hardwareTool("pc_global_home", "Press System Home", "phone_control", "Return to Android home screen via Accessibility", "a11y_home"),
        hardwareTool("pc_global_back", "Press System Back", "phone_control", "Navigate back hands-free", "a11y_back"),
        hardwareTool("pc_global_notif", "Pull Down Notifications", "phone_control", "Open Android notification shade", "a11y_notifs"),
        routeTool("pc_smart_home", "Smart Home & IoT Hub", "phone_control", "Control lights, fans, plugs & custom webhooks", "devices"),
        routeTool("pc_macros", "Voice Routines & Macros", "phone_control", "Automate multi-step commands with one trigger", "macros"),
        aiTool("pc_adb_helper", "Phone Troubleshooting Helper", "phone_control", "Diagnose Android battery, lag, or storage issues", "Describe the phone issue...", "Provide safe, step-by-step Android troubleshooting steps for: {input}"),
        aiTool("pc_macro_designer", "Custom Voice Macro Planner", "phone_control", "Design a multi-step routine you can save", "Routine goal (e.g. Driving Mode)...", "Design a step-by-step Android voice macro with trigger phrase, device settings, and actions for: {input}")
    )

    // 3. Writing & Content (32 tools)
    private val writingCopyTools = listOf(
        aiTool("wc_blog_post", "SEO Blog Article Writer", "writing_copy", "Well-structured long-form article", "Topic & target audience...", "Write an engaging, well-structured blog article with H2 headings and takeaways on: {input}"),
        aiTool("wc_essay", "Academic & Argument Essay", "writing_copy", "Thesis-driven structured essay", "Essay prompt or question...", "Write a balanced, structured essay with clear thesis, supporting arguments, and conclusion on: {input}"),
        aiTool("wc_bengali_story", "Bengali Short Story (গল্প)", "writing_copy", "Literary Bangla fiction with vivid atmosphere", "Theme or plot idea...", "Write an atmospheric, emotionally resonant Bengali short story (বাংলা গল্প) based on: {input}"),
        aiTool("wc_bengali_poem", "Bengali Poem (কবিতা)", "writing_copy", "Rhythmic and evocative Bangla poetry", "Emotion or subject...", "Write a lyrical Bengali poem (কবিতা) with rich imagery about: {input}"),
        aiTool("wc_hindi_shayari", "Hindi Shayari & Gazal Couplets", "writing_copy", "Expressive poetic couplets in Hindi", "Mood or theme...", "Write 6 heartfelt Hindi Shayari couplets (with English meaning if helpful) about: {input}"),
        aiTool("wc_formal_email", "Formal Business Email", "writing_copy", "Crisp, polite professional correspondence", "Purpose & recipient...", "Write a polite, clear, action-oriented formal email for: {input}"),
        aiTool("wc_apology_letter", "Sincere Apology Message", "writing_copy", "Tactful apology for personal or work mistakes", "What happened & relationship...", "Write a genuine, accountable, and respectful apology message regarding: {input}"),
        aiTool("wc_leave_app", "Leave / Sick Application", "writing_copy", "Ready-to-send school or office leave request", "Dates, reason & manager/principal...", "Write a clean formal leave application with subject line for: {input}"),
        aiTool("wc_complaint_letter", "Service Complaint & Refund Letter", "writing_copy", "Firm consumer escalation email", "Company, order & issue...", "Write a firm, factual consumer complaint and refund request email for: {input}"),
        aiTool("wc_grammar_fix", "Grammar & Clarity Polisher", "writing_copy", "Fix errors while preserving your voice", "Paste draft text...", "Correct all grammar, punctuation, and awkward phrasing, and show a brief list of key fixes for: {input}"),
        aiTool("wc_paraphrase", "Smart Paraphraser & Rewriter", "writing_copy", "Rewrite in 3 tones: Casual, Formal, Executive", "Paste text to rewrite...", "Rewrite this text in 3 distinct variations (Crisp Professional, Friendly Conversational, Concise Summary): {input}"),
        aiTool("wc_expand_text", "Idea Expander", "writing_copy", "Turn brief bullet notes into polished prose", "Paste brief bullet points...", "Expand these bullet notes into a cohesive, compelling narrative: {input}"),
        aiTool("wc_tl_dr", "Executive TL;DR Condenser", "writing_copy", "Compress long paragraphs into 3 bullets", "Paste long text...", "Condense this text into a 1-sentence TL;DR plus 3 key bullet points: {input}"),
        aiTool("wc_press_release", "Official Press Release", "writing_copy", "PR-standard launch announcement", "Product/event details...", "Write an AP-style press release with headline, dateline, quote, and boilerplate for: {input}"),
        aiTool("wc_newsletter", "Weekly Newsletter Edition", "writing_copy", "Curated reader-friendly email issue", "Main topic & updates...", "Write an engaging newsletter issue with subject lines, intro story, and CTA for: {input}"),
        aiTool("wc_bio_writer", "Personal & Speaker Bio", "writing_copy", "Short & long bios for events or profiles", "Name, achievements & role...", "Write 3 versions of a compelling bio (1-liner, 50-word, 120-word) for: {input}"),
        aiTool("wc_thank_you", "Thoughtful Thank-You Note", "writing_copy", "Grateful personal or client message", "Who & what for...", "Write a warm, specific thank-you note for: {input}"),
        aiTool("wc_birthday_wish", "Personalized Birthday & Anniversary Wish", "writing_copy", "Heartfelt, funny, or formal wishes", "Person's name, relation & vibe...", "Write 5 personalized, memorable celebration wishes for: {input}"),
        aiTool("wc_invitation", "Event Invitation Card Copy", "writing_copy", "Clean invite text for WhatsApp or print", "Event, date, venue & host...", "Write an inviting, well-formatted invitation message with RSVP details for: {input}"),
        aiTool("wc_story_outline", "Novel & Screenplay Plot Outliner", "writing_copy", "3-act structure, characters & twists", "Premise or genre...", "Create a 3-act story outline with character arcs and plot twists for: {input}"),
        aiTool("wc_dialogue_polish", "Character Dialogue Enhancer", "writing_copy", "Make fictional conversations snappy", "Paste scene or premise...", "Write or punch up natural, subtext-rich dialogue for this scene: {input}"),
        aiTool("wc_quote_curator", "Original Motivational Quotes", "writing_copy", "Memorable one-liners & insights", "Theme (resilience, focus)...", "Write 8 original, non-cliché thoughtful quotes on: {input}"),
        aiTool("wc_faq_writer", "FAQ Section Generator", "writing_copy", "Anticipate and answer top user questions", "Product or service...", "Generate 10 clear Frequently Asked Questions and concise answers for: {input}"),
        aiTool("wc_sop_manual", "User Guide & How-To Article", "writing_copy", "Clear step-by-step instructions", "Software or process...", "Write a beginner-friendly step-by-step user guide with tips and warnings for: {input}"),
        aiTool("wc_review_response", "Customer Review Responder", "writing_copy", "Empathetic replies to good or bad reviews", "Paste customer review...", "Write a professional, empathetic business owner reply to this review: {input}"),
        aiTool("wc_recommendation", "Letter of Recommendation", "writing_copy", "Strong endorsement for job or university", "Candidate strengths & target role...", "Write a detailed, credible letter of recommendation highlighting: {input}"),
        aiTool("wc_condolence", "Sympathy & Condolence Message", "writing_copy", "Gentle words during difficult times", "Recipient & context...", "Write a gentle, supportive, sincere condolence message for: {input}"),
        aiTool("wc_debate_essay", "Balanced Pros & Cons Analysis", "writing_copy", "Objective two-sided breakdown", "Topic or policy...", "Write a fair, thorough Pros vs Cons breakdown with verdict criteria for: {input}"),
        aiTool("wc_humor_roast", "Friendly Lighthearted Roast", "writing_copy", "Playful, clean comedy among friends", "Friend's harmless quirks...", "Write 5 lighthearted, kind-spirited funny jokes/roasts about: {input}"),
        aiTool("wc_caption_craft", "Micro-Story & Photo Caption", "writing_copy", "Short atmospheric captions", "Photo moment or mood...", "Write 8 atmospheric micro-captions (short, poetic, witty) for: {input}"),
        aiTool("wc_book_summary", "Book Concepts & Chapter Breakdown", "writing_copy", "Core mental models from any book", "Book title & author...", "Summarize the core thesis, 5 actionable principles, and memorable takeaways from the book: {input}"),
        aiTool("wc_proofread_tone", "Tone Shift Detector & Editor", "writing_copy", "Spot passive-aggressive or unclear phrasing", "Paste message before sending...", "Analyze the perceived emotional tone of this message and rewrite it to sound confident yet warm: {input}")
    )

    // 4. Study, Science & Exams (30 tools)
    private val studyScienceTools = listOf(
        routeTool("ss_study_board", "Interactive Study Whiteboard", "study_science", "Visual diagrams, formulas & tutor board", "study"),
        aiTool("ss_math_solver", "Step-by-Step Math Solver", "study_science", "Algebra, calculus, geometry & word problems", "Enter equation or math problem...", "Solve this math problem step-by-step, showing every formula, substitution, and verification check: {input}"),
        aiTool("ss_physics_tutor", "Physics Problem & Concept Tutor", "study_science", "Mechanics, optics, circuits & thermodynamics", "Physics question or law...", "Solve and explain the underlying physics principles, units, and intuition for: {input}"),
        aiTool("ss_chemistry_balancer", "Chemistry Equation & Mechanism", "study_science", "Balance reactions & explain bonding", "Chemical reaction or topic...", "Balance equations, explain stoichiometry/mechanisms clearly for: {input}"),
        aiTool("ss_biology_guide", "Biology Systems & Genetics", "study_science", "Anatomy, cell biology & ecology", "Biology topic...", "Explain the biological structure, steps, and key exam keywords for: {input}"),
        aiTool("ss_eli5", "ELI5 Simple Explainer", "study_science", "Understand complex ideas using everyday analogies", "Hard concept...", "Explain this concept as simply as possible using a memorable real-world analogy: {input}"),
        aiTool("ss_flashcards", "Instant Anki Flashcard Maker", "study_science", "Q&A memory cards ready to study", "Chapter or topic...", "Create 12 high-yield Question -> Answer flashcards with memory mnemonics for: {input}"),
        aiTool("ss_mcq_quiz", "Exam MCQ Practice Generator", "study_science", "Timed multiple-choice test with answer key", "Subject & difficulty...", "Generate 8 exam-level MCQs with 4 options each, then provide an answer key with brief explanations for: {input}"),
        aiTool("ss_bcs_upsc", "BCS / Govt Exam GK Drill", "study_science", "Targeted Bangladesh & South Asia competitive prep", "Subject (History, Constitution, Econ)...", "Create a high-yield BCS/competitive exam study note and 6 practice questions on: {input}"),
        aiTool("ss_ielts_writing", "IELTS / TOEFL Essay Band Coach", "study_science", "Score estimate, lexical upgrades & feedback", "Paste essay or prompt...", "Evaluate this IELTS/TOEFL writing (or write a Band 8.5 sample if given only a prompt), highlighting vocabulary upgrades: {input}"),
        aiTool("ss_gre_vocab", "GRE / SAT Word Builder", "study_science", "Root words, synonyms & example sentences", "Words or target score...", "Teach 8 advanced vocabulary words with Latin/Greek roots, mnemonics, and usage for: {input}"),
        aiTool("ss_formula_sheet", "1-Page Formula Cheat Sheet", "study_science", "Last-minute exam revision formulas", "Chapter or exam name...", "Compile a clean, categorized formula cheat sheet with variable definitions for: {input}"),
        aiTool("ss_history_timeline", "Historical Timeline Builder", "study_science", "Chronological events, causes & effects", "Era or historical event...", "Build a chronological timeline with key dates, figures, causes, and impacts of: {input}"),
        aiTool("ss_geography_fact", "World Geography & Geopolitics", "study_science", "Capitals, rivers, trade & borders", "Region or country...", "Provide key geographic features, climate, economy, and strategic facts about: {input}"),
        aiTool("ss_coding_exam", "DSA & Algorithm Dry-Run Tutor", "study_science", "Trace trees, DP, graphs & Big-O complexity", "Algorithm or problem...", "Explain the intuition, dry-run example, code, and Time/Space Big-O complexity for: {input}"),
        aiTool("ss_proof_assistant", "Math & Logic Proof Helper", "study_science", "Induction, contradiction & set proofs", "Theorem statement...", "Outline a rigorous mathematical proof with clear logical steps for: {input}"),
        aiTool("ss_mnemonic", "Memory Palace & Mnemonics", "study_science", "Acronyms and visual memory hooks", "List of facts to memorize...", "Create vivid mnemonics, acronyms, and a mini story to effortlessly memorize: {input}"),
        aiTool("ss_essay_grader", "Assignment Rubric Grader", "study_science", "Critique thesis, evidence & structure", "Paste assignment draft...", "Grade this draft critically for clarity, evidence, structure, and suggest exact improvements: {input}"),
        aiTool("ss_thesis_topic", "Research Paper & Thesis Topics", "study_science", "Novel academic angles & methodology", "Field of study...", "Propose 5 original academic research/thesis topics with research questions and methodology for: {input}"),
        aiTool("ss_citation_fmt", "APA / IEEE / MLA Citation Helper", "study_science", "Format bibliographies accurately", "Paste source details...", "Format this reference cleanly in APA 7th, MLA 9th, and IEEE styles: {input}"),
        aiTool("ss_stats_helper", "Statistics & Probability Solver", "study_science", "Distributions, p-values & hypothesis tests", "Problem or dataset...", "Solve and interpret this statistics/probability question clearly: {input}"),
        aiTool("ss_economics_model", "Micro & Macro Economics Tutor", "study_science", "Supply/demand, inflation, GDP & game theory", "Economic concept...", "Explain the economic theory, graph intuition, and real-world example of: {input}"),
        aiTool("ss_philosophy", "Philosophy & Critical Thinking", "study_science", "Break down thinkers & logical fallacies", "Philosopher or dilemma...", "Analyze the core arguments, counterpoints, and modern relevance of: {input}"),
        aiTool("ss_astronomy", "Space & Astrophysics Explorer", "study_science", "Stars, black holes, orbits & missions", "Space question...", "Explain this astronomy/astrophysics topic clearly with scale comparisons: {input}"),
        aiTool("ss_literature", "Literature & Poem Analysis", "study_science", "Themes, symbolism & literary devices", "Book/poem name or excerpt...", "Analyze themes, literary devices, historical context, and symbolism in: {input}"),
        aiTool("ss_study_schedule", "Exam Countdown Study Plan", "study_science", "Day-by-day syllabus revision calendar", "Subjects & days left...", "Build a realistic daily study and spaced-repetition revision plan for: {input}"),
        aiTool("ss_lab_report", "Science Lab Report Structurer", "study_science", "Abstract, apparatus, error analysis", "Experiment & observations...", "Structure a clean scientific lab report with hypothesis, method, and error analysis for: {input}"),
        aiTool("ss_case_study", "Medical / Law / MBA Case Analyzer", "study_science", "Systematic framework breakdown", "Paste case facts...", "Break down this case study into key issues, evidence, differential options, and recommendation: {input}"),
        aiTool("ss_feynman_test", "Feynman Understanding Checker", "study_science", "Test what you explain and spot gaps", "Explain a topic in your words...", "Evaluate my explanation using the Feynman technique, point out gaps or misconceptions, and refine it: {input}"),
        aiTool("ss_science_fair", "STEM Project Idea Generator", "study_science", "Hands-on science/engineering builds", "Grade level & interests...", "Suggest 4 practical, impressive STEM project ideas with materials list and hypothesis for: {input}")
    )

    // 5. Coding, Web & Terminal (32 tools)
    private val codingDevTools = listOf(
        routeTool("cd_coding_studio", "Website & Coding Lab", "coding_dev", "Live HTML preview, GitHub push, Vercel deploy & ZIP", "coding"),
        routeTool("cd_terminal", "Android Terminal & Dev Toolbox", "coding_dev", "Shell runner, Base64, SHA-256, JSON, UUID & Regex", "terminal"),
        aiTool("cd_python_script", "Python Automation Script", "coding_dev", "Clean Python 3 scripts & CLI tools", "Task to automate...", "Write clean, well-commented Python 3 code with error handling and requirements for: {input}"),
        aiTool("cd_kotlin_compose", "Kotlin & Jetpack Compose UI", "coding_dev", "Material 3 composables & state flows", "Screen or component idea...", "Write idiomatic Kotlin + Jetpack Compose Material 3 code following clean MVVM practices for: {input}"),
        aiTool("cd_react_next", "React / Next.js Component", "coding_dev", "TypeScript functional components & hooks", "UI component spec...", "Write clean TypeScript React/Tailwind component code for: {input}"),
        aiTool("cd_sql_query", "SQL Query & Schema Architect", "coding_dev", "Optimized joins, indexes & migrations", "Tables & query goal...", "Write optimized SQL schema/queries and explain index considerations for: {input}"),
        aiTool("cd_bug_debugger", "Stack Trace & Bug Debugger", "coding_dev", "Find root cause & exact fix fast", "Paste error log or buggy code...", "Identify the root cause of this bug/stack trace and provide the exact corrected code: {input}"),
        aiTool("cd_code_review", "Senior Security Code Review", "coding_dev", "Check performance, leaks & OWASP flaws", "Paste code snippet...", "Perform a thorough senior code review checking bugs, security risks, readability, and performance: {input}"),
        aiTool("cd_regex_builder", "Regex Pattern & Test Cases", "coding_dev", "Write and explain regular expressions", "Describe text to match...", "Generate the exact Regex pattern, break down every token, and provide matching/non-matching examples for: {input}"),
        aiTool("cd_unit_tests", "Unit Test Suite Generator", "coding_dev", "JUnit, PyTest, or Jest edge-case tests", "Paste function or class...", "Write comprehensive unit tests covering happy paths, boundaries, and error cases for: {input}"),
        aiTool("cd_git_helper", "Git & Merge Conflict Doctor", "coding_dev", "Safe rebase, cherry-pick & undo commands", "Describe Git situation...", "Give the exact, safe Git commands to resolve this situation without losing work: {input}"),
        aiTool("cd_docker_compose", "Dockerfile & Compose Builder", "coding_dev", "Production multi-stage container setup", "Stack (Node, FastAPI, Postgres)...", "Write an optimized multi-stage Dockerfile and docker-compose.yml for: {input}"),
        aiTool("cd_api_design", "REST / GraphQL API Spec Designer", "coding_dev", "Endpoints, status codes & JSON payloads", "Resource/feature name...", "Design clean RESTful API endpoints, request/response JSON payloads, and status codes for: {input}"),
        aiTool("cd_bash_script", "Linux Bash / Termux Scripter", "coding_dev", "Safe shell one-liners & scripts", "What should the script do?...", "Write a safe, portable Bash shell script with argument checks for: {input}"),
        aiTool("cd_tailwind_ui", "HTML + Tailwind Landing Section", "coding_dev", "Responsive modern section markup", "Section type (pricing, hero)...", "Write responsive HTML + Tailwind CSS markup for: {input}"),
        aiTool("cd_refactor", "Clean Code Refactorer", "coding_dev", "Eliminate nesting & extract pure helpers", "Paste messy code...", "Refactor this code for readability, modularity, and low cyclomatic complexity: {input}"),
        aiTool("cd_convert_lang", "Code Language Translator", "coding_dev", "Convert Python ↔ Kotlin ↔ JS ↔ C++", "Target language + paste code...", "Convert the following code cleanly into the target language while preserving semantics: {input}"),
        aiTool("cd_system_design", "System Architecture Blueprint", "coding_dev", "Load balancers, queues, caching & DBs", "System (e.g. URL shortener, chat)...", "Design a scalable system architecture (components, DB schema, caching, bottlenecks) for: {input}"),
        aiTool("cd_cyber_audit", "AppSec Threat Modeling", "coding_dev", "Identify auth, injection & secret risks", "Describe app flow or endpoint...", "Perform a defensive AppSec threat model highlighting mitigations for: {input}"),
        aiTool("cd_cron_expr", "Cron Schedule Generator", "coding_dev", "Exact crontab syntax & next runs", "Schedule in plain English...", "Convert this schedule into a standard Cron expression and explain each field: {input}"),
        aiTool("cd_nginx_conf", "Nginx Reverse Proxy Config", "coding_dev", "TLS, gzip, WebSocket & rate limiting", "Domain & upstream port...", "Write a secure Nginx server block configuration with WebSocket/TLS headers for: {input}"),
        aiTool("cd_github_actions", "CI/CD GitHub Actions Workflow", "coding_dev", "Automated build, test & release YAML", "Language/platform...", "Write a clean `.github/workflows/ci.yml` pipeline with caching and tests for: {input}"),
        aiTool("cd_json_to_model", "JSON to Kotlin/TS Data Classes", "coding_dev", "Generate typed models with serializers", "Paste sample JSON...", "Convert this JSON payload into clean Kotlin `@Serializable` data classes and TypeScript interfaces: {input}"),
        aiTool("cd_readme_gen", "GitHub README.md Architect", "coding_dev", "Badges, setup steps & architecture docs", "Project name & features...", "Write a crisp, developer-friendly `README.md` with installation, usage, and architecture for: {input}"),
        aiTool("cd_leetcode_hint", "Coding Interview Hint Coach", "coding_dev", "Progressive hints without spoiling solution", "Problem statement...", "Give 3 progressive hints (Brute force -> Key observation -> Optimal approach) without jumping straight to code for: {input}"),
        aiTool("cd_complexity", "Big-O Performance Optimizer", "coding_dev", "Speed up slow loops & memory hogs", "Paste slow code...", "Analyze time/space complexity bottlenecks and provide an optimized version of: {input}"),
        aiTool("cd_firebase_rules", "Firestore Security Rules Auditor", "coding_dev", "Zero-trust auth & schema checks", "Describe collections & access...", "Write strict, least-privilege Firestore security rules and explain each match rule for: {input}"),
        aiTool("cd_arduino_esp32", "Arduino / ESP32 IoT Firmware", "coding_dev", "Sensors, Wi-Fi webhooks & relays", "Board & sensor/actuator...", "Write clean Arduino/ESP32 C++ sketch code with wiring pinout notes for: {input}"),
        aiTool("cd_wordpress_elementor", "WordPress / Elementor Snippet Helper", "coding_dev", "Custom CSS, hooks & layout structure", "Goal in WordPress/Elementor...", "Provide safe WordPress CSS/PHP snippet or Elementor layout structure for: {input}"),
        aiTool("cd_chrome_ext", "Browser Extension Starter", "coding_dev", "Manifest V3 background & content scripts", "Extension idea...", "Create a Manifest V3 Chrome extension starter (`manifest.json` + JS) for: {input}"),
        aiTool("cd_changelog", "Commit Log to Release Notes", "coding_dev", "Group raw commits into user-facing notes", "Paste git commit messages...", "Transform these raw commits into polished user-facing Release Notes (Added, Improved, Fixed): {input}"),
        aiTool("cd_naming_var", "Semantic Variable & API Namer", "coding_dev", "Clear naming suggestions for classes/endpoints", "Describe what it does...", "Suggest 8 clean, idiomatic names for functions/classes/routes that: {input}")
    )

    // 6. Markets, Finance & Business (30 tools)
    private val marketsFinanceTools = listOf(
        routeTool("mf_markets_studio", "Live Markets & Calculators", "markets_finance", "Live FX rates, Crypto tracker, EMI, SIP & Profit calculators", "markets"),
        routeTool("mf_web_research", "Real-Time Financial Web Research", "markets_finance", "Search live headlines & market citations", "research"),
        aiTool("mf_market_brief", "Daily Market & Macro Brief", "markets_finance", "Live web-sourced market & tech overview", "Market, currency, or sector...", "Fetch live web info and deliver an objective market & macro briefing (distinguishing verified facts from commentary) on: {input}", web = true),
        aiTool("mf_startup_pitch", "Investor Pitch Deck Outline", "markets_finance", "10-slide Sequoia-style deck structure", "Startup idea & traction...", "Create a crisp 10-slide investor pitch deck outline (Problem, Solution, Market, Moat, Unit Economics) for: {input}"),
        aiTool("mf_business_plan", "Lean 1-Page Business Plan", "markets_finance", "Value prop, channels, costs & revenue", "Business idea...", "Create a practical 1-page Lean Canvas business plan for: {input}"),
        aiTool("mf_swot", "Strategic SWOT Analyzer", "markets_finance", "Strengths, Weaknesses, Opportunities, Threats", "Company or venture...", "Perform an insightful SWOT analysis with actionable counter-moves for: {input}"),
        aiTool("mf_pricing_tier", "SaaS & Service Pricing Architect", "markets_finance", "Good-Better-Best tiers & anchoring", "Product & target buyer...", "Design a 3-tier pricing structure with psychology rationale and margin notes for: {input}"),
        aiTool("mf_unit_econ", "CAC / LTV Unit Economics Check", "markets_finance", "Evaluate payback period & margins", "Price, cost, churn or CAC...", "Calculate and interpret unit economics (gross margin, LTV:CAC guidance, break-even) for: {input}"),
        aiTool("mf_negotiation", "Salary & Deal Negotiation Coach", "markets_finance", "Tactful anchors & counter-offer scripts", "Deal context & numbers...", "Craft a win-win negotiation strategy with exact counter-offer scripts for: {input}"),
        aiTool("mf_b2b_proposal", "Client Project Proposal Writer", "markets_finance", "Scope, milestones, deliverables & terms", "Client project & budget...", "Write a polished B2B project proposal with scope, timeline, and deliverables for: {input}"),
        aiTool("mf_invoice_breakdown", "Tax & Invoice Line-Item Helper", "markets_finance", "Clear scope breakdown for billing", "Work completed & rate...", "Format a clear professional invoice summary and payment terms for: {input}"),
        aiTool("mf_personal_budget", "Zero-Based Monthly Budgeter", "markets_finance", "Allocate income across needs, wants & savings", "Monthly income & major bills...", "Build a realistic monthly budget plan with savings targets and debt payoff order for: {input}"),
        aiTool("mf_emergency_fund", "Emergency Fund & Runway Planner", "markets_finance", "Calculate 6-month safety buffer", "Monthly expenses & current savings...", "Calculate target emergency fund runway and a step-by-step savings schedule for: {input}"),
        aiTool("mf_debt_snowball", "Debt Payoff Snowball vs Avalanche", "markets_finance", "Compare fastest interest-saving strategy", "List debts, balances & APRs...", "Compare Avalanche vs Snowball payoff plans with monthly priority steps for: {input}"),
        aiTool("mf_stock_checklist", "Stock Fundamental Due Diligence", "markets_finance", "P/E, cash flow, moat & red flags guide", "Company or ticker...", "Provide a structured fundamental due-diligence checklist and key questions to research (non-advisory) for: {input}", web = true),
        aiTool("mf_crypto_risk", "Crypto Risk & Tokenomics Explainer", "markets_finance", "Supply schedule, utility & custody safety", "Token or protocol name...", "Explain tokenomics, security model, and risk factors objectively (not financial advice) for: {input}", web = true),
        aiTool("mf_real_estate", "Rent vs Buy Decision Analyzer", "markets_finance", "Compare mortgage cost, appreciation & rent", "Home price, rent & city...", "Analyze Rent vs Buy financial trade-offs and opportunity cost for: {input}"),
        aiTool("mf_freelance_rate", "Freelance Hourly Rate Calculator", "markets_finance", "Factor taxes, non-billable hours & profit", "Desired annual income & billable hrs...", "Calculate sustainable hourly and day rates factoring overhead, downtime, and profit margin for: {input}"),
        aiTool("mf_ecommerce_margin", "E-Commerce & F-Commerce Profit Check", "markets_finance", "Factor COGS, delivery returns & ROAS", "Product cost, price & ad spend...", "Break down true net margin including COD return rate, shipping, and ad CPA for: {input}"),
        aiTool("mf_grant_app", "Startup Grant & Accelerator App", "markets_finance", "Crisp impact & innovation answers", "Startup summary...", "Draft compelling grant/accelerator application responses for: {input}"),
        aiTool("mf_partnership_pitch", "Joint Venture & Partnership Pitch", "markets_finance", "Mutual value outreach proposal", "Partner brand & synergy...", "Write a clear partnership pitch emphasizing mutual upside for: {input}"),
        aiTool("mf_okr_finance", "Quarterly Revenue OKRs", "markets_finance", "Objectives & measurable Key Results", "Team or business goal...", "Create 3 measurable quarterly financial/growth OKRs for: {input}"),
        aiTool("mf_supply_chain", "Vendor & Supplier Comparison Matrix", "markets_finance", "Evaluate cost, MOQ, lead time & reliability", "Product & vendor criteria...", "Build a vendor evaluation scorecard and RFQ questions for: {input}"),
        aiTool("mf_contract_review", "Contract Clause Plain-English Explainer", "markets_finance", "Spot indemnity, lock-in & IP terms", "Paste contract clause...", "Explain this clause in plain language, noting obligations and questions to verify with a lawyer: {input}"),
        aiTool("mf_kpi_dashboard", "Business KPI Selector", "markets_finance", "Pick 5 metrics that actually matter", "Business model...", "Recommend the top 5 North-Star and health KPIs with formulas for: {input}"),
        aiTool("mf_cost_cutting", "Burn Rate & SaaS Cost Auditor", "markets_finance", "Trim waste without hurting growth", "List current expenses...", "Suggest high-impact, low-pain expense optimizations for: {input}"),
        aiTool("mf_remittance", "Cross-Border Remittance Fee Guide", "markets_finance", "Compare FX spread & wire options", "Corridor (e.g. USD to BDT)...", "Explain FX spread, hidden fees, and optimization tips for sending money on corridor: {input}"),
        aiTool("mf_sales_objection", "Sales Objection Handler", "markets_finance", "Respond to 'too expensive' or 'later'", "Product & common objection...", "Write 5 empathetic, persuasive sales objection responses for: {input}"),
        aiTool("mf_board_update", "Monthly Investor Update Email", "markets_finance", "Highlights, lowlights, metrics & asks", "Month updates...", "Format a transparent, concise investor update email from these notes: {input}"),
        aiTool("mf_break_even", "Break-Even Volume Estimator", "markets_finance", "Units needed to cover fixed costs", "Fixed cost, unit cost & price...", "Compute exact break-even units and revenue with sensitivity table for: {input}")
    )

    // 7. Marketing, SEO & Creator Hub (30 tools)
    private val marketingSeoTools = listOf(
        routeTool("ms_marketing_studio", "Full Marketing & Creator Hub", "marketing_seo", "Ad copy, SEO, Reels hooks, funnels & SWOT builder", "marketing"),
        aiTool("ms_seo_keywords", "SEO Keyword Cluster Finder", "marketing_seo", "Primary, long-tail & search intent groups", "Niche or seed keyword...", "Generate 20 clustered SEO keywords grouped by Informational, Commercial, and Transactional intent for: {input}"),
        aiTool("ms_meta_tags", "SEO Title & Meta Description Maker", "marketing_seo", "Pixel-length CTR-optimized page tags", "Page topic & keyword...", "Write 5 high-CTR SEO Title tags (<60 chars) and Meta Descriptions (<155 chars) for: {input}"),
        aiTool("ms_fb_ads", "Facebook & Instagram Ad Copy", "marketing_seo", "PAS & AIDA frameworks with creatives", "Offer & target audience...", "Write 3 high-converting Meta ad variations (Hook, Body, Headline, CTA) for: {input}"),
        aiTool("ms_google_ads", "Google Search Responsive Ads", "marketing_seo", "30-char headlines & 90-char descriptions", "Service & location...", "Write 10 Google Search ad headlines (<=30 chars) and 4 descriptions (<=90 chars) for: {input}"),
        aiTool("ms_youtube_hook", "YouTube Titles, Thumbnails & Hooks", "marketing_seo", "Curiosity-gap titles & first 30s script", "Video topic...", "Generate 8 clickable YouTube titles, 4 thumbnail text ideas, and a gripping 30-second intro hook for: {input}"),
        aiTool("ms_reels_script", "Reels / TikTok / Shorts Script", "marketing_seo", "Fast-paced 30-45s vertical video plan", "Topic or product...", "Write a 35-second Reels/Shorts script with visual shot list, captions, and hook for: {input}"),
        aiTool("ms_carousel", "Instagram / LinkedIn Carousel Slides", "marketing_seo", "7-slide save-worthy educational deck", "Topic...", "Design a 7-slide Instagram/LinkedIn carousel (Slide 1 Hook -> Value -> Slide 7 CTA) about: {input}"),
        aiTool("ms_linkedin_post", "LinkedIn Thought-Leadership Post", "marketing_seo", "Story-led post with crisp formatting", "Lesson or milestone...", "Write an authentic, high-engagement LinkedIn post with hook and discussion prompt for: {input}"),
        aiTool("ms_product_desc", "High-Converting Product Listing", "marketing_seo", "Benefit bullets for Daraz/Amazon/Shopify", "Product features...", "Write a persuasive e-commerce product title, 5 benefit-driven bullets, and description for: {input}"),
        aiTool("ms_tagline", "Brand Names, Taglines & Slogans", "marketing_seo", "Memorable brand positioning options", "Business vibe & niche...", "Brainstorm 10 original brand names and 8 punchy taglines for: {input}"),
        aiTool("ms_email_drip", "5-Email Welcome & Nurture Sequence", "marketing_seo", "Automated onboarding & conversion drip", "Lead magnet or offer...", "Outline and draft a 5-email automated nurture sequence (Welcome -> Value -> Case -> Offer -> Last Call) for: {input}"),
        aiTool("ms_cold_dm", "Non-Spammy Cold Outreach DM", "marketing_seo", "Personalized value-first message", "Target role & service...", "Write 3 concise, value-first cold outreach DMs/emails without spammy clichés for: {input}"),
        aiTool("ms_content_cal", "30-Day Social Content Calendar", "marketing_seo", "Balanced pillars: Educate, Inspire, Sell", "Brand & platforms...", "Build a 30-day social media content calendar with daily post angles and formats for: {input}"),
        aiTool("ms_landing_hero", "Landing Page Above-the-Fold Copy", "marketing_seo", "Hero H1, subhead, social proof & CTA", "Product & pain point...", "Write conversion-focused landing page hero copy (3 H1 options, subheadline, CTA, value bullets) for: {input}"),
        aiTool("ms_hashtag_set", "Niche Hashtag Mix Strategist", "marketing_seo", "Broad + mid + micro community tags", "Post topic & platform...", "Create 3 balanced hashtag sets (High, Medium, Niche) for maximum organic discovery on: {input}"),
        aiTool("ms_competitor_angle", "Competitor Differentiation Angles", "marketing_seo", "Positioning hooks that stand out", "Your brand vs competitors...", "Identify 5 sharp positioning angles and unique selling propositions for: {input}"),
        aiTool("ms_customer_avatar", "Ideal Buyer Persona Builder", "marketing_seo", "Demographics, fears, triggers & objections", "Product & price point...", "Build a detailed Ideal Customer Profile (pain points, desires, objections, media habits) for: {input}"),
        aiTool("ms_ab_test_ideas", "CRO A/B Test Hypothesis Generator", "marketing_seo", "Improve signup & checkout conversion", "Page or funnel step...", "Propose 6 data-backed CRO A/B test hypotheses for boosting conversions on: {input}"),
        aiTool("ms_influencer_brief", "Influencer Campaign Creative Brief", "marketing_seo", "Deliverables, talking points & dos/don'ts", "Campaign & product...", "Create a clear creator/influencer campaign brief for: {input}"),
        aiTool("ms_launch_roadmap", "Product Hunt / App Launch Checklist", "marketing_seo", "Pre-launch, launch day & post-launch", "App or product...", "Create a 14-day product launch marketing checklist for: {input}"),
        aiTool("ms_quiz_funnel", "Interactive Lead-Magnet Quiz Idea", "marketing_seo", "Engaging quiz questions that segment leads", "Business niche...", "Design a 5-question lead-generation quiz with result buckets for: {input}"),
        aiTool("ms_testimonial_req", "Client Testimonial Prompt Script", "marketing_seo", "Questions that pull specific ROI quotes", "Client type...", "Write a polite testimonial request message with 4 easy prompts clients can answer for: {input}"),
        aiTool("ms_webinar_outline", "60-Minute Webinar Slide Outline", "marketing_seo", "Teach, build trust & transition to offer", "Webinar topic...", "Create a 60-minute high-value webinar script and slide structure for: {input}"),
        aiTool("ms_local_seo", "Google Business Profile Optimizer", "marketing_seo", "Local keywords, posts & Q&A", "Local business & city...", "Optimize a Google Business Profile description, service list, and 4 weekly update posts for: {input}"),
        aiTool("ms_sms_promo", "Flash Sale SMS & WhatsApp Broadcast", "marketing_seo", "Short urgent promo without sounding spammy", "Offer & deadline...", "Write 4 concise WhatsApp/SMS promotional broadcasts with clear opt-out etiquette for: {input}"),
        aiTool("ms_pr_pitch", "Journalist & Podcast Guest Pitch", "marketing_seo", "Relevant story angle for media coverage", "Your story & target outlet...", "Write a tailored media/podcast guest pitch highlighting why their audience will care about: {input}"),
        aiTool("ms_repurpose", "1-to-10 Content Repurposing Plan", "marketing_seo", "Turn one long video/post into 10 assets", "Source content summary...", "Show how to repurpose this piece into 10 distinct posts across YouTube, Reels, X, LinkedIn, and Blog: {input}"),
        aiTool("ms_brand_voice", "Brand Voice & Style Guidelines", "marketing_seo", "Define vocabulary, humor & do/don't rules", "Brand personality...", "Create a concise Brand Voice Guide (archetype, 4 tone pillars, do/don't examples) for: {input}"),
        aiTool("ms_sponsorship_deck", "Creator Sponsorship Media Kit", "marketing_seo", "Pitch brands as a YouTuber or blogger", "Channel niche & audience...", "Draft a creator sponsorship pitch email and package tiers for: {input}")
    )

    // 8. Documents & Office Suite (28 tools)
    private val docsOfficeTools = listOf(
        routeTool("do_documents_hub", "Document Hub (PDF/DOCX/XLSX/PPTX)", "docs_office", "Create, view, summarize & share real office files", "files"),
        aiTool("do_resume_ats", "Resume / CV ATS Optimizer", "docs_office", "Quantify impact & match job keywords", "Paste resume bullet points & role...", "Rewrite these resume bullets using strong action verbs, metrics, and ATS keywords for: {input}"),
        aiTool("do_cover_letter", "Tailored Cover Letter", "docs_office", "Match experience directly to job spec", "Role, company & your highlights...", "Write a concise, high-impact tailored cover letter for: {input}"),
        aiTool("do_meeting_minutes", "Meeting Notes to Action Table", "docs_office", "Decisions, owners & deadlines", "Paste raw meeting notes...", "Convert these raw notes into structured Meeting Minutes (Decisions, Action Items with Owner & Deadline): {input}"),
        aiTool("do_meeting_agenda", "30/60-Min Meeting Agenda Builder", "docs_office", "Time-boxed agenda that ends on time", "Meeting purpose & attendees...", "Create a tight, time-boxed meeting agenda with pre-read expectations for: {input}"),
        aiTool("do_sop_writer", "Standard Operating Procedure (SOP)", "docs_office", "Repeatable team workflow checklist", "Process name...", "Write a numbered Standard Operating Procedure (Purpose, Scope, Step-by-Step, QA Check) for: {input}"),
        aiTool("do_excel_formula", "Excel / Google Sheets Formula Solver", "docs_office", "XLOOKUP, QUERY, SUMIFS & pivot tips", "Describe sheet columns & goal...", "Provide the exact Excel/Google Sheets formula, explain each argument, and handle errors for: {input}"),
        aiTool("do_apps_script", "Google Sheets Apps Script Helper", "docs_office", "Automate spreadsheets & emails", "Automation goal...", "Write clean Google Apps Script JavaScript with setup instructions for: {input}"),
        aiTool("do_slide_deck", "Presentation Slide Content Builder", "docs_office", "Slide-by-slide headlines, bullets & speaker notes", "Presentation topic & slides count...", "Design a slide-by-slide presentation outline with concise bullets and speaker notes for: {input}"),
        aiTool("do_exec_summary", "1-Page Executive Memo", "docs_office", "Amazon-style crisp 6-pager/1-pager", "Project or proposal...", "Write an executive decision memo (Context, Options Considered, Recommendation, Risks) for: {input}"),
        aiTool("do_project_charter", "Project Charter & RACI Matrix", "docs_office", "Roles, milestones & risk register", "Project overview...", "Create a Project Charter including scope, milestones, RACI matrix, and top risks for: {input}"),
        aiTool("do_prd_writer", "Product Requirements Doc (PRD)", "docs_office", "User stories, acceptance criteria & edge cases", "Feature idea...", "Write a clean Product Requirements Document (Problem, User Stories, Acceptance Criteria, Metrics) for: {input}"),
        aiTool("do_weekly_report", "Weekly Status Update Builder", "docs_office", "Shipped, in-progress & blockers", "List rough work done...", "Turn these rough notes into a crisp Weekly Status Update (Shipped, Next, Blockers): {input}"),
        aiTool("do_csv_cleaner", "Data Table & CSV Formatter", "docs_office", "Structure messy text into clean CSV rows", "Paste messy list or text...", "Transform this unstructured text into clean, properly escaped CSV table format: {input}"),
        aiTool("do_policy_draft", "Company HR / Remote Work Policy", "docs_office", "Clear internal guidelines", "Policy topic...", "Draft a clear, fair internal company policy template covering: {input}"),
        aiTool("do_onboarding_doc", "New Hire 30-60-90 Day Plan", "docs_office", "Structured ramp-up milestones", "Job title...", "Create a 30-60-90 day onboarding plan for a new: {input}"),
        aiTool("do_postmortem", "Blameless Incident Postmortem", "docs_office", "Timeline, 5 Whys & preventive actions", "Describe outage or issue...", "Write a structured blameless postmortem (Impact, Timeline, Root Cause 5-Whys, Action Items) for: {input}"),
        aiTool("do_rfc_doc", "Engineering Design Doc / RFC", "docs_office", "Trade-offs, schema & rollout plan", "Technical change...", "Write an engineering RFC / Design Doc detailing alternatives and migration plan for: {input}"),
        aiTool("do_survey_design", "Customer Feedback Survey Maker", "docs_office", "Unbiased Likert & open-ended questions", "What do you want to learn?...", "Design an unbiased 8-question user research survey for: {input}"),
        aiTool("do_handbook", "Team Playbook Outline", "docs_office", "Culture, communication & workflows", "Team size & type...", "Outline a practical team playbook covering async communication, rituals, and handoffs for: {input}"),
        aiTool("do_doc_compare", "Compare & Diff Two Texts", "docs_office", "Spot subtle changes between drafts", "Paste Draft A and Draft B...", "Compare both versions carefully and list every meaningful change or discrepancy: {input}"),
        aiTool("do_jargon_buster", "Legalese & Jargon Translator", "docs_office", "Convert dense official text to plain talk", "Paste official notice/text...", "Translate this dense bureaucratic/technical text into simple everyday language: {input}"),
        aiTool("do_grant_report", "NGO / Impact Summary Report", "docs_office", "Outcomes, beneficiaries & lessons", "Program details...", "Draft a structured impact & outcomes summary report for: {input}"),
        aiTool("do_checklist_pdf", "Printable Operations Checklist", "docs_office", "Pre-flight verification sheet", "Workflow name...", "Create a categorized printable inspection/launch checklist for: {input}"),
        aiTool("do_glossary", "Domain Glossary Builder", "docs_office", "Define 15 key industry terms clearly", "Industry or field...", "Build a concise 15-term glossary with plain definitions for: {input}"),
        aiTool("do_kpi_narrative", "Spreadsheet Numbers to Insights", "docs_office", "Explain trends & anomalies in metrics", "Paste table or metrics...", "Analyze these numbers, identify top trends/anomalies, and summarize executive insights: {input}"),
        aiTool("do_training_manual", "Staff Training Workshop Plan", "docs_office", "Modules, exercises & quiz", "Skill to teach staff...", "Outline a half-day interactive staff training workshop with hands-on exercises for: {input}"),
        aiTool("do_handover_doc", "Role Handover Transition Doc", "docs_office", "Accounts, recurring tasks & contacts", "Role & key projects...", "Create a thorough role handover document template customized for: {input}"),
        aiTool("do_rfp_response", "RFP / Tender Bid Response", "docs_office", "Compliance matrix & capability pitch", "RFP requirements summary...", "Draft a structured RFP capability response with compliance table and differentiators for: {input}"),
        aiTool("do_executive_deck", "Board Meeting Quarterly Deck", "docs_office", "Metrics, strategy, risks & asks", "Quarter highlights...", "Outline an 8-slide quarterly board deck with talking points for: {input}")
    )

    // 9. Vision, Photos & Image AI (28 tools)
    private val visionPhotosTools = listOf(
        routeTool("vp_camera_vision", "Live Camera & Screen Vision AI", "vision_photos", "Inspect objects, math, errors & active screen", "vision"),
        routeTool("vp_meri_photos", "Meri Photos Smart Gallery", "vision_photos", "Organize photos, run Vision OCR & AI captions", "photos"),
        routeTool("vp_image_studio", "ARFIN AI Image Creator", "vision_photos", "Generate artwork, logos, wallpapers & scenes", "image_gen"),
        aiTool("vp_prompt_architect", "AI Image Prompt Enhancer", "vision_photos", "Upgrade simple ideas with lighting & lens specs", "Simple image idea...", "Expand this basic concept into 3 ultra-detailed AI art prompts (Cinematic, Minimal Vector, Portrait Photo): {input}"),
        aiTool("vp_logo_brief", "Logo & Brand Identity Concept", "vision_photos", "Color hex codes, typography & symbol ideas", "Brand name & vibe...", "Design a brand identity concept (color palette, font pairing, symbol metaphor, and image prompt) for: {input}"),
        aiTool("vp_color_palette", "UI & Poster Color Palette Maker", "vision_photos", "Accessible contrast & harmonious palettes", "Mood or theme...", "Generate 3 cohesive 5-color palettes with hex codes and usage roles (BG, Surface, Accent) for: {input}"),
        aiTool("vp_thumbnail_idea", "Clickable Thumbnail Concept Designer", "vision_photos", "Composition, focal point & 3-word text", "Video topic...", "Design 3 high-CTR YouTube thumbnail compositions (subject expression, contrast, 3-word overlay) for: {input}"),
        aiTool("vp_photo_pose", "Portrait & Travel Pose Guide", "vision_photos", "Natural framing & lighting angles", "Location & outfit vibe...", "Suggest 6 natural camera poses, framing angles, and golden-hour tips for: {input}"),
        aiTool("vp_camera_settings", "DSLR / Mobile Pro Camera Settings", "vision_photos", "ISO, shutter speed & aperture tips", "Lighting & subject (e.g. night street)...", "Recommend optimal manual camera settings (ISO, Shutter, Aperture/EV, White Balance) for: {input}"),
        aiTool("vp_ui_ux_critique", "UI/UX Layout & Hierarchy Guide", "vision_photos", "Spacing, readability & conversion audit", "Describe screen or layout...", "Give a thorough Material 3 / modern UI/UX design critique and layout checklist for: {input}"),
        aiTool("vp_poster_layout", "Event Flyer & Poster Wireframe", "vision_photos", "Typography scale & visual hierarchy", "Event details...", "Outline a balanced poster layout (headline hierarchy, focal art, info grid) for: {input}"),
        aiTool("vp_room_decor", "Room & Desk Setup Makeover", "vision_photos", "Lighting, acoustics & aesthetic placement", "Room size & budget...", "Suggest an aesthetic desk/room makeover with lighting temperatures and layout tips for: {input}"),
        aiTool("vp_outfit_color", "Outfit Color Coordination Stylist", "vision_photos", "Smart pairing for occasions", "Occasion & base piece...", "Suggest 4 sharp, flattering outfit color combinations and accessories for: {input}"),
        aiTool("vp_alt_text", "Accessible Image Alt-Text Writer", "vision_photos", "Clear screen-reader descriptions", "Describe the image...", "Write concise, accurate WCAG-compliant alt text and SEO filename for: {input}"),
        aiTool("vp_storyboard", "Short Film / Ad Storyboard Frames", "vision_photos", "Shot-by-shot camera movement & framing", "Scene concept...", "Write a 6-frame visual storyboard (Shot type, Camera move, Visuals, Audio) for: {input}"),
        aiTool("vp_svg_icon", "Custom Vector SVG Icon Generator", "vision_photos", "Clean standalone SVG code", "Icon concept...", "Write clean, minimal, valid `<svg>` markup (24x24 viewBox) depicting: {input}"),
        aiTool("vp_font_pairing", "Editorial & App Font Pairing", "vision_photos", "Display + Body Google Font combos", "App or brand style...", "Recommend 4 Google Font display + body pairings with size ratios for: {input}"),
        aiTool("vp_packaging_copy", "Product Packaging Layout Guide", "vision_photos", "Front panel, nutrition/spec & trust badges", "Product name...", "Plan front and back packaging panel elements and hierarchy for: {input}"),
        aiTool("vp_architecture_viz", "Architectural Concept Visualizer", "vision_photos", "Materials, daylighting & facade style", "Building type & climate...", "Describe an architectural concept (materials, ventilation, facade, AI render prompt) for: {input}"),
        aiTool("vp_tattoo_sketch", "Minimalist Symbolic Sketch Concept", "vision_photos", "Fine-line art symbolism & placement", "Meaning or symbols...", "Design 3 symbolic fine-line artwork concepts and prompt descriptions for: {input}"),
        aiTool("vp_sticker_pack", "Chat Sticker Pack Concept Creator", "vision_photos", "Expressive mascot emotions list", "Character idea...", "Plan an 8-sticker expressive pack (poses, captions, art prompt) featuring: {input}"),
        aiTool("vp_wallpaper_prompt", "AMOLED & Neumorphic Wallpaper Prompts", "vision_photos", "Tailored 9:16 phone wallpaper prompts", "Theme...", "Write 5 crisp 9:16 mobile wallpaper generation prompts tailored for: {input}"),
        aiTool("vp_comic_strip", "4-Panel Comic Strip Writer", "vision_photos", "Setup, escalation & punchline panels", "Characters & topic...", "Script a witty 4-panel comic strip with visual cues and dialogue bubbles about: {input}"),
        aiTool("vp_infographic", "Infographic Data Story Designer", "vision_photos", "Turn stats into visual blocks", "Topic or stats...", "Structure a vertical infographic (Title, 4 visual chart blocks, Callout stat) for: {input}"),
        aiTool("vp_meme_caption", "Trending Meme Concept & Captions", "vision_photos", "Relatable clean humor captions", "Relatable situation...", "Write 6 relatable, clean meme concepts and captions about: {input}"),
        aiTool("vp_watermark_policy", "Photography Portfolio Curating Guide", "vision_photos", "Sequencing & client gallery tips", "Photography niche...", "Advise how to curate, sequence, and present a winning photography portfolio for: {input}"),
        aiTool("vp_3d_blender", "3D Modeling & Lighting Tips", "vision_photos", "Blender topology, shaders & 3-point light", "Object to model...", "Outline modeling steps, shader node settings, and lighting setup in Blender for: {input}"),
        aiTool("vp_photo_story", "Gallery Memory Storyteller", "vision_photos", "Turn travel photos into a travelogue", "Trip highlights...", "Write a warm, nostalgic photo-album journal narrative weaving together: {input}"),
        aiTool("vp_brand_moodboard", "Visual Brand Moodboard Prompt", "vision_photos", "Textures, lighting & typography vibe", "Brand niche...", "Create a detailed visual moodboard specification (textures, colors, typography, imagery) for: {input}"),
        aiTool("vp_lightroom_preset", "Lightroom / Snapseed Color Grading", "vision_photos", "Tone curve, HSL & split-toning recipe", "Desired photo look (e.g. moody film)...", "Give exact Lightroom/Snapseed editing slider values (Exposure, Shadows, HSL, Tone Curve) for: {input}")
    )

    // 10. Productivity & Career (30 tools)
    private val productivityCareerTools = listOf(
        routeTool("pr_journal_mood", "Daily Journal & Mood Coach", "productivity_career", "Track daily mood, diary & get AI reflection", "journal"),
        routeTool("pr_planner_alarms", "Alarms, Timers & Task Planner", "productivity_career", "System alarms, timers, calendar & tasks", "productivity"),
        routeTool("pr_memory_vault", "Long-Term Memory Vault", "productivity_career", "Inspect & pin facts ARFIN remembers", "memory"),
        routeTool("pr_agent_mode", "Autonomous Multi-Step Agent", "productivity_career", "Plan & run multi-tool workflows with logs", "agent"),
        aiTool("pr_interview_mock", "Mock Job Interview Simulator", "productivity_career", "Role-specific questions + STAR sample answers", "Target job title & stack...", "Ask 5 tough interview questions (behavioral + technical) and provide A+ STAR answers for: {input}"),
        aiTool("pr_star_story", "STAR Behavioral Answer Polisher", "productivity_career", "Situation, Task, Action, Result formatter", "Rough project story...", "Format this experience into a punchy 90-second STAR interview answer: {input}"),
        aiTool("pr_linkedin_headline", "LinkedIn Headline & About Overhaul", "productivity_career", "Keyword-rich profile positioning", "Role, skills & achievements...", "Write 5 standout LinkedIn headlines and an engaging About summary for: {input}"),
        aiTool("pr_time_block", "Hyper-Focused Time-Block Day Plan", "productivity_career", "Hour-by-hour deep work + breaks", "Today's tasks & hours...", "Build a realistic time-blocked schedule with energy management and buffers for: {input}"),
        aiTool("pr_eisenhower", "Eisenhower Priority Matrix", "productivity_career", "Do, Schedule, Delegate, Delete triage", "Dump all pending tasks...", "Sort these tasks into the 4 Eisenhower quadrants (Urgent/Important) and highlight top 3 MITs: {input}"),
        aiTool("pr_procrastination", "2-Minute Anti-Procrastination Kickstart", "productivity_career", "Break giant overwhelming tasks into micro-steps", "Task you're avoiding...", "Break this intimidating task into effortless 5-minute starter micro-steps: {input}"),
        aiTool("pr_decision_matrix", "Weighted Decision Matrix", "productivity_career", "Objective scoring when torn between choices", "Options & what matters most...", "Build a weighted pros/cons scoring matrix to help decide cleanly between: {input}"),
        aiTool("pr_morning_routine", "Custom Morning & Night Routine", "productivity_career", "Sustainable 30-min habit stack", "Wake time & goals...", "Design a realistic, energizing morning and wind-down evening routine tailored for: {input}"),
        aiTool("pr_habit_stack", "21-Day Habit Tracker Blueprint", "productivity_career", "Cue, craving, response & reward design", "Habit to build or break...", "Create a behavioral habit-building blueprint with friction-removal tips for: {input}"),
        aiTool("pr_career_switch", "Career Pivot & Upskill Roadmap", "productivity_career", "90-day skill bridge & portfolio plan", "Current role -> Target role...", "Build a realistic 90-day upskilling and portfolio roadmap to transition for: {input}"),
        aiTool("pr_freelance_profile", "Upwork / Fiverr Gig Profile Writer", "productivity_career", "Client-centric gig title, packages & bio", "Service you offer...", "Write an attention-grabbing freelance profile bio and 3-tier gig packages for: {input}"),
        aiTool("pr_upwork_bid", "Winning Freelance Cover Proposal", "productivity_career", "Hook client in first 2 lines", "Paste client job post...", "Write a crisp, tailored freelance proposal (hook, relevant proof, smart clarifying question) for: {input}"),
        aiTool("pr_performance_review", "Self-Appraisal & Promotion Case", "productivity_career", "Articulate impact clearly to your manager", "List work done this quarter...", "Turn these accomplishments into a persuasive self-evaluation and promotion case: {input}"),
        aiTool("pr_difficult_talk", "Difficult Work Conversation Script", "productivity_career", "Set boundaries or raise feedback calmly", "Situation with teammate/boss...", "Script a calm, respectful, constructive conversation approach for: {input}"),
        aiTool("pr_goal_breakdown", "12-Week Year Goal Breakdown", "productivity_career", "Turn annual dreams into weekly sprints", "Big 12-week goal...", "Break this 12-week goal into weekly execution milestones and leading indicators: {input}"),
        aiTool("pr_digital_detox", "Phone & Focus Detox Protocol", "productivity_career", "Reduce doomscrolling without missing essentials", "Distractions & screen time...", "Create a practical 7-day digital minimalism and focus reset plan for: {input}"),
        aiTool("pr_networking_msg", "Coffee Chat & Mentor Outreach", "productivity_career", "Respectful message busy people reply to", "Who you're reaching out to...", "Write 2 short, respectful outreach messages to request a 15-min chat with: {input}"),
        aiTool("pr_portfolio_case", "Portfolio Project Case Study Writer", "productivity_career", "Problem, process, trade-offs & outcome", "Project details...", "Structure a compelling portfolio case study for: {input}"),
        aiTool("pr_weekly_review", "Sunday Weekly Reset Prompts", "productivity_career", "Reflect, clear inbox & plan top wins", "Focus area this week...", "Generate a 15-minute Sunday weekly review checklist and reflection prompts tailored to: {input}"),
        aiTool("pr_team_standup", "Daily Async Standup Formatter", "productivity_career", "Yesterday, Today, Blockers in 30 secs", "Rough work notes...", "Format a clean, scannable daily standup update from: {input}"),
        aiTool("pr_burnout_recovery", "Burnout Recovery & Pacing Plan", "productivity_career", "Spot exhaustion & lower cognitive load", "What's draining you...", "Suggest gentle, actionable workload triage and recovery boundaries for: {input}"),
        aiTool("pr_side_hustle", "Skill-Based Side Income Ideas", "productivity_career", "Low-capital weekend project ideas", "Your current skills & hours/wk...", "Propose 5 realistic skill-matched side projects with first-week validation steps for: {input}"),
        aiTool("pr_reading_plan", "Curated Book & Learning List", "productivity_career", "Top 5 foundational books to master a craft", "Skill or domain...", "Recommend 5 high-signal books/resources in progression order with why each matters for: {input}"),
        aiTool("pr_second_brain", "PARA / Notion Vault Organizer", "productivity_career", "Projects, Areas, Resources, Archive setup", "What you track...", "Design a clean personal knowledge workspace (folders, tags, review cadence) for: {input}"),
        aiTool("pr_public_speaking", "Q&A Tough Question Prep", "productivity_career", "Anticipate hard audience questions", "Talk or presentation topic...", "Predict 6 challenging audience Q&A questions and provide composed answers for: {input}"),
        aiTool("pr_retire_clarity", "Life Vision & Values Compass", "productivity_career", "Align daily time with top values", "Current crossroads...", "Guide a structured values clarification and 1-year clarity exercise around: {input}")
    )

    // 11. Health, Food & Daily Life (28 tools)
    private val healthLifestyleTools = listOf(
        aiTool("hl_bmi_tdee", "BMI, BMR & Daily Calorie Estimator", "health_lifestyle", "Calculate energy targets & macro split", "Age, weight kg, height cm, activity...", "Calculate BMI, estimated BMR/TDEE (Mifflin-St Jeor), and balanced protein/carb/fat guidance (educational only) for: {input}"),
        aiTool("hl_home_workout", "No-Equipment Home Workout Plan", "health_lifestyle", "Warmup, circuit & cooldown", "Fitness level & target area...", "Create a safe 25-minute zero-equipment home workout with sets, reps, and form cues for: {input}"),
        aiTool("hl_gym_split", "Custom Gym Strength Split", "health_lifestyle", "Push/Pull/Legs or Upper/Lower plan", "Days per week & goal...", "Build a structured gym training split with progressive overload guidance for: {input}"),
        aiTool("hl_yoga_stretch", "Desk Neck & Back Stretch Routine", "health_lifestyle", "10-min mobility relief for long sitting", "Tight area (neck, lower back)...", "Provide a gentle 10-minute mobility & stretching flow with breathing cues for: {input}"),
        aiTool("hl_deshi_meal", "Bengali & South Asian Healthy Meal Plan", "health_lifestyle", "Balanced nutrition with local foods (dal, fish, rice)", "Goal (fat loss/muscle) & budget...", "Create a practical 7-day healthy Bengali/South Asian meal plan using accessible local ingredients for: {input}"),
        aiTool("hl_fridge_recipe", "Fridge Leftover Recipe Chef", "health_lifestyle", "Cook delicious meals with what's at home", "List ingredients you have...", "Create 3 tasty step-by-step recipes using mainly these ingredients: {input}"),
        aiTool("hl_grocery_list", "Smart Categorized Grocery List", "health_lifestyle", "Produce, protein, pantry & spices", "Meal plan or household size...", "Generate an organized aisle-by-aisle grocery shopping list for: {input}"),
        aiTool("hl_calorie_lookup", "Food Nutrition & Macro Breakdown", "health_lifestyle", "Estimate calories, protein, carbs & fiber", "Dish & portion size...", "Estimate calories, protein, carbs, fats, and healthy swaps for: {input}"),
        aiTool("hl_water_hydration", "Hydration & Electrolyte Planner", "health_lifestyle", "Fluid intake based on climate & sweat", "Weight, climate & exercise...", "Calculate daily hydration targets and electrolyte tips for: {input}"),
        aiTool("hl_sleep_hygiene", "Deep Sleep Reset Routine", "health_lifestyle", "Circadian rhythm, caffeine cutoff & room temp", "Sleep issue...", "Design an evidence-based sleep hygiene protocol to improve sleep quality for: {input}"),
        aiTool("hl_breathing_box", "Box Breathing & Stress Relief Guide", "health_lifestyle", "4-4-4-4 nervous system reset", "Current stress trigger...", "Guide a 3-minute physiological sigh / box breathing reset and grounding technique for: {input}"),
        aiTool("hl_running_5k", "Couch-to-5K Running Coach", "health_lifestyle", "Walk/jog intervals & pace progression", "Current stamina & weeks...", "Create a progressive running plan with pace cues and recovery days for: {input}"),
        aiTool("hl_high_protein_veg", "High-Protein Vegetarian Meals", "health_lifestyle", "Paneer, lentils, soy, chickpeas & seeds", "Daily protein goal...", "Suggest 6 delicious high-protein vegetarian/vegan meals with grams of protein for: {input}"),
        aiTool("hl_chai_smoothie", "Healthy Smoothies & Herbal Infusions", "health_lifestyle", "Low-sugar energizing drinks", "Goal (energy, digestion, pre-workout)...", "Share 5 quick nutritious smoothie/tea recipes for: {input}"),
        aiTool("hl_skin_care", "Simple Evidence-Based Skincare Guide", "health_lifestyle", "Cleanser, moisturizer & SPF basics", "Skin type (oily, dry, sensitive)...", "Outline a gentle, minimalist AM/PM skincare routine (non-medical general info) for: {input}"),
        aiTool("hl_eye_strain", "20-20-20 Screen Eye Relief Plan", "health_lifestyle", "Protect vision during long coding/study", "Daily screen hours...", "Create an eye-comfort setup checklist (lighting, distance, breaks) for: {input}"),
        aiTool("hl_cooking_swap", "Healthy Ingredient Substitutions", "health_lifestyle", "Missing eggs, butter, or sugar?", "Ingredient to replace & dish...", "Suggest the best culinary substitutions with exact ratios for: {input}"),
        aiTool("hl_spice_guide", "Masala & Spice Pairing Guide", "health_lifestyle", "Balance heat, tang & aroma like a chef", "Dish or cuisine...", "Explain the key spice blend ratios and tempering technique for: {input}"),
        aiTool("hl_home_clean", "15-Minute Speed Cleaning Plan", "health_lifestyle", "Declutter rooms without overwhelm", "Room or mess type...", "Give a fast 15-minute systematic declutter & cleaning checklist for: {input}"),
        aiTool("hl_plant_care", "Indoor Plant Care Doctor", "health_lifestyle", "Watering, sunlight & yellow leaf fixes", "Plant name & symptom...", "Diagnose common indoor plant care issues and suggest watering/light fixes for: {input}"),
        aiTool("hl_pet_care", "Pet Routine & Enrichment Guide", "health_lifestyle", "Play, feeding & training tips", "Pet type & age...", "Share positive-reinforcement care, feeding schedule, and enrichment ideas for: {input}"),
        aiTool("hl_ergonomics", "Chair & Desk Posture Auditor", "health_lifestyle", "Monitor height, wrists & lumbar support", "Desk setup details...", "Audit ergonomic alignment from monitor top to feet placement for: {input}"),
        aiTool("hl_meal_prep", "Sunday Batch Meal-Prep Plan", "health_lifestyle", "Prep 4 days of lunches in 90 minutes", "Preferred proteins & carbs...", "Design an efficient 90-minute Sunday meal-prep sequence for: {input}"),
        aiTool("hl_tea_coffee", "Specialty Coffee & Tea Brew Ratios", "health_lifestyle", "Pour-over, French press & masala chai", "Brew method & cups...", "Give exact water-to-leaf/coffee ratios, grind, temperature, and steep time for: {input}"),
        aiTool("hl_stain_removal", "Fabric & Stain Removal Fixer", "health_lifestyle", "Coffee, ink, oil & curry stain rescue", "Stain type & fabric...", "Give safe step-by-step stain treatment instructions before washing for: {input}"),
        aiTool("hl_first_aid_kit", "Home & Travel First-Aid Checklist", "health_lifestyle", "Essential bandages, ORS & meds list", "Trip or home context...", "Compile a well-organized home/travel first-aid kit checklist (general preparedness) for: {input}"),
        aiTool("hl_festive_menu", "Dinner Party & Eid/Puja Menu Planner", "health_lifestyle", "Starters, mains, dessert & prep timeline", "Guest count & vibe...", "Design a cohesive festive dinner menu with make-ahead timeline for: {input}"),
        aiTool("hl_parenting_activity", "Screen-Free Kids Activity Ideas", "health_lifestyle", "Creative indoor crafts & brain games", "Child's age & interests...", "Suggest 6 engaging screen-free educational activities with household items for: {input}"),
        aiTool("hl_posture_reminder", "Ergonomic Stretch Micro-Breaks", "health_lifestyle", "2-minute desk reset hourly", "Work hours & posture pain...", "Create a 2-minute hourly micro-break stretch sequence targeting: {input}"),
        aiTool("hl_tiffin_ideas", "Healthy School & Office Tiffin Box", "health_lifestyle", "Mess-free, stays fresh 5 hours", "Dietary preferences...", "Suggest 7 tasty, mess-free healthy lunchbox/tiffin recipes for: {input}")
    )

    // 12. Translation, Travel & Games (30 tools)
    private val translateGamesTools = listOf(
        routeTool("tg_games_hub", "Games with ARFIN (5 Playable Games)", "translate_games", "Tic-Tac-Toe, 2048, Memory Flip, AI Trivia & RPG", "games"),
        aiTool("tg_en_to_bn", "English → Bengali (বাংলা) Translator", "translate_games", "Natural idiomatic Bangla translation", "Enter English text...", "Translate this into natural, fluent Bengali (বাংলা) — preserving tone and meaning — and note any nuanced phrases: {input}"),
        aiTool("tg_bn_to_en", "Bengali (বাংলা) → English Translator", "translate_games", "Polished natural English translation", "বাংলা টেক্সট লিখুন...", "Translate this Bengali text into clear, idiomatic English (plus a slightly more formal variant): {input}"),
        aiTool("tg_en_to_hi", "English → Hindi (हिन्दी) Translator", "translate_games", "Clean Hindi in Devanagari + Hinglish guide", "Enter English text...", "Translate this into natural Hindi (हिन्दी Devanagari) plus easy Hinglish pronunciation: {input}"),
        aiTool("tg_bn_hi_bridge", "Bengali ↔ Hindi Bridge Translator", "translate_games", "Direct natural translation between BN & HI", "Enter Bengali or Hindi text...", "Translate cleanly between Bengali (বাংলা) and Hindi (हिन्दी) with pronunciation tips: {input}"),
        aiTool("tg_polyglot", "Multi-Language Phrasebook (AR/JP/ES/FR)", "translate_games", "Travel phrases in Arabic, Japanese, Spanish, French", "Phrase & target language...", "Translate this phrase into Arabic, Spanish, French, and Japanese with phonetic pronunciation: {input}"),
        aiTool("tg_idioms", "Cultural Idioms & Proverb Explainer", "translate_games", "Understand local sayings & equivalents", "Idiom or proverb...", "Explain the origin, meaning, and closest Bengali/Hindi/English equivalents for: {input}"),
        aiTool("tg_trip_itinerary", "Day-by-Day Travel Itinerary Builder", "translate_games", "Sights, transit, food & hidden gems", "Destination, days & budget...", "Create a practical day-by-day travel itinerary (morning/afternoon/evening, local eats, transit tips) for: {input}", web = true),
        aiTool("tg_packing_list", "Zero-Forget Travel Packing List", "translate_games", "Weather-matched clothes, docs & tech", "Destination, season & trip length...", "Build a categorized packing checklist tailored to weather and activities for: {input}"),
        aiTool("tg_budget_trip", "Trip Cost & Budget Estimator", "translate_games", "Flights, stays, food & daily pocket budget", "City, days & travel style...", "Break down a realistic travel budget estimate (budget, mid-range, comfort) for: {input}"),
        aiTool("tg_visa_prep", "Visa Document Checklist Guide", "translate_games", "Standard tourist/student prep checklist", "Country & visa type...", "List standard visa preparation documents, financial proof tips, and cover letter outline (verify official embassy site) for: {input}", web = true),
        aiTool("tg_local_food", "Must-Try Street Food & Culture Guide", "translate_games", "Dishes, tipping etiquette & local customs", "City or country...", "Recommend top authentic dishes, street food safety tips, and cultural etiquette in: {input}"),
        aiTool("tg_weekend_getaway", "Quick Weekend Trip Ideas", "translate_games", "Relaxing 2-day escapes nearby", "Starting city & vibe...", "Suggest 4 refreshing weekend getaway ideas with travel time and highlights from: {input}"),
        aiTool("tg_riddle_master", "Brain Teasers & Logic Riddles", "translate_games", "Challenging puzzles with hidden hints", "Difficulty or theme...", "Give me 5 clever logic riddles (put answers separated at the very bottom under 'Solutions') on: {input}"),
        aiTool("tg_chess_coach", "Chess Opening & Tactics Coach", "translate_games", "Plans, traps & middle-game ideas", "Opening or position (e.g. Sicilian)...", "Explain the core ideas, typical plans, and traps to avoid in chess opening/topic: {input}"),
        aiTool("tg_cricket_stats", "Cricket Strategy & Live Match Trivia", "translate_games", "Field placements, bowling matchups & facts", "Team, player, or match situation...", "Analyze tactical cricket strategy or fetch latest verified cricket info on: {input}", web = true),
        aiTool("tg_football_tactics", "Football Formations & Tactics", "translate_games", "4-3-3 vs 3-5-2 pressing & transitions", "Team or tactical question...", "Break down football formations, pressing triggers, and counter-tactics for: {input}"),
        aiTool("tg_trivia_host", "Custom Party Trivia Round Host", "translate_games", "10 fun mixed-difficulty questions", "Topic (Movies, Anime, 90s, Science)...", "Generate a 10-question party trivia quiz with escalating difficulty and an answer key on: {input}"),
        aiTool("tg_twenty_questions", "Word & Mystery Guessing Clues", "translate_games", "Fun group guessing clues", "Category...", "Create 5 progressive mystery-clue rounds (5 clues each, hardest to easiest) for category: {input}"),
        aiTool("tg_story_collab", "Co-Op Interactive Story Starter", "translate_games", "Branching narrative you steer", "Setting & hero...", "Start an atmospheric interactive story with 3 distinct next-move choices at the end set in: {input}"),
        aiTool("tg_movie_picker", "Mood-Matched Movie & Series Finder", "translate_games", "Non-spoiler pitches tailored to mood", "Mood, genre & languages...", "Recommend 6 critically loved movies/series matching this mood (include why, no spoilers): {input}"),
        aiTool("tg_anime_guide", "Anime Watch Order & Recs", "translate_games", "Filler skip guides & hidden gems", "Favorite anime or genre...", "Recommend 6 tailored anime with watch order / vibe match based on: {input}"),
        aiTool("tg_dream_interpreter", "Symbolic Dream Journal Explorer", "translate_games", "Reflective psychological metaphor lens", "Describe your dream...", "Offer a thoughtful, grounded symbolic reflection on themes and emotions in this dream: {input}"),
        aiTool("tg_astro_fun", "Fun Constellation & Sky Tonight", "translate_games", "Stars, planets & mythology stories", "Month & hemisphere...", "Share visible constellations, star mythology, and stargazing tips for: {input}"),
        aiTool("tg_gift_finder", "Thoughtful Gift Idea Concierge", "translate_games", "Meaningful ideas under your budget", "Person, hobbies & budget...", "Suggest 7 creative, thoughtful gift ideas tailored specifically to: {input}"),
        aiTool("tg_gift_wrap_note", "Gift Card Message Maker", "translate_games", "Short sweet card notes", "Occasion & gift...", "Write 5 short, charming gift card messages to attach to: {input}"),
        aiTool("tg_etiquette", "Global Dining & Social Etiquette", "translate_games", "Respectful manners anywhere", "Country or formal event...", "Summarize key social, dining, and greeting etiquette do's and don'ts for: {input}"),
        aiTool("tg_scam_shield", "Travel & Online Scam Spotter", "translate_games", "Identify red flags before paying", "Suspicious offer or message...", "Analyze potential scam red flags and safe verification steps for: {input}"),
        aiTool("tg_bangladesh_guide", "Discover Bangladesh Heritage Guide", "translate_games", "Sundarbans, Sylhet, Cox's Bazar & history", "District or landmark...", "Provide travel tips, history, best season, and local cuisine highlights for: {input}"),
        aiTool("tg_fun_facts", "Mind-Blowing Verified Trivia Facts", "translate_games", "Surprising true facts to share", "Topic...", "Share 7 surprising, true, conversation-starting facts about: {input}")
    )

    fun countByCategory(categoryId: String): Int =
        allTools.count { it.categoryId == categoryId }
}
