package hu.partygames.games.online.table

/** A little embarrassing, but nobody has to blush for long. */
internal val CheekyQuestions: List<ProfileQuestion> = ProfileLevel.CHEEKY.questions(
    question(
        "misdial",
        text(
            "Kit hívtál fel véletlenül, pedig nagyon nem kellett volna?",
            "Whom did you call by accident and really should not have?",
        ),
        text(
            "Kit hívott fel véletlenül {name}, pedig nem kellett volna?",
            "Whom did {name} call by accident and regret it?",
        ),
    ),
    question(
        "hoax",
        text(
            "Mi a legnagyobb kamu, amit bevettek tőled?",
            "What is the biggest lie people ever believed from you?",
        ),
        text(
            "Mi a legnagyobb kamu, amit bevettek tőle: {name}?",
            "What is the biggest lie people believed from {name}?",
        ),
    ),
    question(
        "excuse",
        text(
            "Mi a legbénább kifogásod, ami bevált?",
            "What is your lamest excuse that worked?",
        ),
        text(
            "Mi {name} legbénább kifogása, ami bevált?",
            "What is {name}'s lamest excuse that worked?",
        ),
        text(
            "Ez tökéletes kifogás a főnöknek: {answer}.",
            "A perfect excuse for any boss: {answer}.",
        ),
    ),
    question(
        "banned",
        text(
            "Honnan küldtek el vagy tiltottak ki?",
            "Where have you been thrown out of or banned from?",
        ),
        text(
            "Honnan küldték el vagy tiltották ki: {name}?",
            "Where has {name} been thrown out of or banned from?",
        ),
    ),
    question(
        "broken",
        text(
            "Mit törtél el, amit nem vallottál be?",
            "What did you break and never own up to?",
        ),
        text(
            "Mit tört el {name}, amit nem vallott be?",
            "What did {name} break and never own up to?",
        ),
    ),
    question(
        "tears",
        text(
            "Min sírtál, amin senki más nem szokott?",
            "What made you cry that makes nobody else cry?",
        ),
        text(
            "Min sírt {name}, amin senki más nem szokott?",
            "What made {name} cry that makes nobody else cry?",
        ),
    ),
    question(
        "guilty",
        text(
            "Mit nézel vagy hallgatsz, amit letagadsz?",
            "What do you watch or listen to and deny it?",
        ),
        text(
            "Mit néz vagy hallgat {name}, amit letagad?",
            "What does {name} watch or listen to and deny it?",
        ),
        text(
            "Ezt mindenkinek látnia vagy hallania kell: {answer}.",
            "Everybody must see or hear this: {answer}.",
        ),
    ),
    question(
        "quarrel",
        text(
            "Mi volt a legnevetségesebb veszekedésed oka?",
            "What was your silliest quarrel about?",
        ),
        text(
            "Min veszekedett {name} a legnevetségesebben?",
            "What was {name}'s silliest quarrel about?",
        ),
        text(
            "Ezért megéri összeveszni: {answer}.",
            "This is worth a quarrel: {answer}.",
        ),
    ),
    question(
        "borrowed",
        text(
            "Mit kértél kölcsön, amit sosem adtál vissza?",
            "What did you borrow and never give back?",
        ),
        text(
            "Mit kért kölcsön {name}, amit sosem adott vissza?",
            "What did {name} borrow and never give back?",
        ),
    ),
    question(
        "expert",
        text(
            "Mihez szoktál úgy tenni, mintha értenél?",
            "What do you pretend to know about?",
        ),
        text(
            "Mihez tesz úgy {name}, mintha értene?",
            "What does {name} pretend to know about?",
        ),
    ),
    question(
        "photos",
        text(
            "Miről van túl sok kép a telefonodon?",
            "What do you have too many photos of on your phone?",
        ),
        text(
            "Miről van túl sok kép {name} telefonján?",
            "What does {name} have too many photos of?",
        ),
    ),
    question(
        "wrongchat",
        text(
            "Mit küldtél el véletlenül rossz embernek?",
            "What did you send to the wrong person?",
        ),
        text(
            "Mit küldött el {name} véletlenül rossz embernek?",
            "What did {name} send to the wrong person?",
        ),
    ),
    question(
        "leaving",
        text(
            "Mit csinálsz valójában, amikor azt írod: „már úton vagyok”?",
            "What are you really doing when you write “on my way”?",
        ),
        text(
            "Mit csinál {name}, amikor azt írja: „már úton vagyok”?",
            "What is {name} really doing when writing “on my way”?",
        ),
    ),
    question(
        "surprise",
        text(
            "Mit nem nézne ki belőled senki?",
            "What would nobody ever guess about you?",
        ),
        text(
            "Mit nem nézne ki senki belőle: {name}?",
            "What would nobody ever guess about {name}?",
        ),
    ),
    question(
        "runaway",
        text(
            "Miért rohannál el a saját esküvődről?",
            "What would make you run from your own wedding?",
        ),
        text(
            "Miért rohanna el {name} a saját esküvőjéről?",
            "What would make {name} run from the wedding?",
        ),
        text(
            "Emiatt el szabad rohanni az esküvőről: {answer}.",
            "A good reason to run from a wedding: {answer}.",
        ),
    ),
    question(
        "million",
        text(
            "Mit nem tennél meg egymillió euróért sem?",
            "What would you not do even for a million euros?",
        ),
        text(
            "Mit nem tenne meg {name} egymillió euróért sem?",
            "What would {name} not do even for a million euros?",
        ),
        text(
            "Ezt száz euróért is bárki megtenné: {answer}.",
            "Anyone would do this for a hundred euros: {answer}.",
        ),
    ),
    question(
        "boss",
        text(
            "Mit mondanál a főnöködnek vagy tanárodnak, ha nem lenne következménye?",
            "What would you tell your boss or teacher if you could?",
        ),
        text(
            "Mit mondana {name} a főnökének vagy tanárának büntetlenül?",
            "What would {name} tell a boss or teacher freely?",
        ),
    ),
    question(
        "dance",
        text(
            "Melyik számra táncolsz titokban a konyhában?",
            "Which song do you secretly dance to in the kitchen?",
        ),
        text(
            "Melyik számra táncol {name} titokban a konyhában?",
            "Which song does {name} secretly dance to in the kitchen?",
        ),
    ),
    question(
        "search",
        text(
            "Mi volt az utolsó furcsa dolog, amire rákerestél?",
            "What was the last odd thing you searched for?",
        ),
        text(
            "Mi volt az utolsó furcsa dolog, amire {name} rákeresett?",
            "What was the last odd thing {name} searched for?",
        ),
    ),
    question(
        "fail",
        text(
            "Mi volt életed legnagyobb égése egy mondatban?",
            "What was your greatest embarrassment, in a few words?",
        ),
        text(
            "Mi volt {name} legnagyobb égése?",
            "What was {name}'s greatest embarrassment?",
        ),
    ),
    question(
        "haircut",
        text(
            "Melyik korszakodról törölnél le minden képet?",
            "Which phase of yours should have no photos left?",
        ),
        text(
            "Melyik korszakáról törölne le minden képet {name}?",
            "Which phase would {name} delete all photos of?",
        ),
    ),
    question(
        "odd",
        text(
            "Mit csinálsz, amikor biztosan senki sem lát?",
            "What do you do when nobody can possibly see you?",
        ),
        text(
            "Mit csinál {name}, amikor biztosan senki sem látja?",
            "What does {name} do when nobody can see?",
        ),
    ),
)
