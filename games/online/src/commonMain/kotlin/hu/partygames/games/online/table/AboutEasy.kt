package hu.partygames.games.online.table

/** Quick, light and good for anybody. */
internal val EasyQuestions: List<ProfileQuestion> = ProfileLevel.EASY.questions(
    question(
        "food",
        text(
            "Mit ennél, ha örökké csak egyféle ételt ehetnél?",
            "What would you eat if you could only ever eat one dish?",
        ),
        text(
            "Mit enne {name}, ha örökké csak egyféle ételt ehetne?",
            "What would {name} eat if there were only one dish forever?",
        ),
        text(
            "{answer}: ezt örökké lehetne enni.",
            "{answer}: you could eat it forever.",
        ),
    ),
    question(
        "place",
        text(
            "Hol jártál a legmesszebb innen?",
            "What is the farthest place you have been?",
        ),
        text(
            "Hol járt {name} a legmesszebb innen?",
            "What is the farthest place {name} has been?",
        ),
    ),
    question(
        "skill",
        text(
            "Miben vagy meglepően jó?",
            "What are you surprisingly good at?",
        ),
        text(
            "Miben meglepően jó {name}?",
            "What is {name} surprisingly good at?",
        ),
    ),
    question(
        "job",
        text(
            "Mi volt az első munkád?",
            "What was your first job?",
        ),
        text(
            "Mi volt {name} első munkája?",
            "What was {name}'s first job?",
        ),
    ),
    question(
        "fear",
        text(
            "Mitől félsz, amitől senki más?",
            "What are you afraid of that nobody else is?",
        ),
        text(
            "Mitől fél {name}, amitől senki más?",
            "What is {name} afraid of that nobody else is?",
        ),
    ),
    question(
        "hill",
        text(
            "Melyik apróságon tudnál órákig vitatkozni?",
            "Which tiny thing could you argue about for hours?",
        ),
        text(
            "Melyik apróságon tudna órákig vitatkozni {name}?",
            "Which tiny thing could {name} argue about for hours?",
        ),
    ),
    question(
        "waste",
        text(
            "Mi a legfeleslegesebb dolog, amit valaha vettél?",
            "What is the most useless thing you ever bought?",
        ),
        text(
            "Mi a legfeleslegesebb dolog, amit {name} valaha vett?",
            "What is the most useless thing {name} ever bought?",
        ),
        text(
            "Mindenkinek szüksége van erre: {answer}.",
            "Everybody needs this: {answer}.",
        ),
    ),
    question(
        "animal",
        text(
            "Melyik a legnagyobb állat, amit puszta kézzel legyőznél?",
            "What is the largest animal you could beat bare-handed?",
        ),
        text(
            "Melyik a legnagyobb állat, amit {name} szerinte legyőzne?",
            "What is the largest animal {name} claims to beat?",
        ),
        text(
            "Ezt bárki legyőzi puszta kézzel: {answer}.",
            "Anyone could beat this bare-handed: {answer}.",
        ),
    ),
    question(
        "lottery",
        text(
            "Mi lenne az első hülyeség, amit lottónyereményből vennél?",
            "What silly thing would you buy first with a lottery win?",
        ),
        text(
            "Milyen hülyeséget venne először {name}, ha nyerne a lottón?",
            "What silly thing would {name} buy first with a lottery win?",
        ),
    ),
    question(
        "smell",
        text(
            "Melyik furcsa szagot szereted?",
            "Which odd smell do you love?",
        ),
        text(
            "Melyik furcsa szagot szereti {name}?",
            "Which odd smell does {name} love?",
        ),
        text(
            "Ez a világ legjobb illata: {answer}.",
            "The best smell in the world: {answer}.",
        ),
    ),
    question(
        "believed",
        text(
            "Milyen butaságban hittél gyerekként?",
            "What nonsense did you believe as a child?",
        ),
        text(
            "Milyen butaságban hitt {name} gyerekként?",
            "What nonsense did {name} believe as a child?",
        ),
    ),
    question(
        "gift",
        text(
            "Mi a legrosszabb ajándék, amit kaptál?",
            "What is the worst present you ever got?",
        ),
        text(
            "Mi a legrosszabb ajándék, amit {name} kapott?",
            "What is the worst present {name} ever got?",
        ),
        text(
            "Ez tökéletes ajándék: {answer}.",
            "This makes a perfect present: {answer}.",
        ),
    ),
    question(
        "film",
        text(
            "Melyik filmet láttad a legtöbbször?",
            "Which film have you seen the most times?",
        ),
        text(
            "Melyik filmet látta {name} a legtöbbször?",
            "Which film has {name} seen the most times?",
        ),
    ),
    question(
        "overrated",
        text(
            "Mit imád mindenki, csak te nem?",
            "What does everybody love except you?",
        ),
        text(
            "Mit imád mindenki, csak {name} nem?",
            "What does everybody love except {name}?",
        ),
        text(
            "Ez borzasztóan túl van értékelve: {answer}.",
            "This is terribly overrated: {answer}.",
        ),
    ),
    question(
        "talent",
        text(
            "Mivel indulnál egy tehetségkutatón?",
            "What would your talent show act be?",
        ),
        text(
            "Mivel indulna {name} egy tehetségkutatón?",
            "What would {name}'s talent show act be?",
        ),
    ),
    question(
        "zombies",
        text(
            "Mit kapnál fel elsőként, ha jönnének a zombik?",
            "What would you grab first if zombies came?",
        ),
        text(
            "Mit kapna fel elsőként {name}, ha jönnének a zombik?",
            "What would {name} grab first if zombies came?",
        ),
        text(
            "Zombik ellen ez a legjobb fegyver: {answer}.",
            "The best weapon against zombies: {answer}.",
        ),
    ),
    question(
        "word",
        text(
            "Melyik szót használod túl gyakran?",
            "Which word do you use too often?",
        ),
        text(
            "Melyik szót használja túl gyakran {name}?",
            "Which word does {name} use too often?",
        ),
    ),
    question(
        "label",
        text(
            "Mi állna a rád ragasztott figyelmeztető címkén?",
            "What would the warning label on you say?",
        ),
        text(
            "Mi állna a {name} hátára ragasztott figyelmeztető címkén?",
            "What would the warning label on {name} say?",
        ),
    ),
    question(
        "museum",
        text(
            "Melyik tárgyad kerülne be a rólad szóló múzeumba?",
            "Which thing of yours belongs in the museum about you?",
        ),
        text(
            "Melyik tárgya kerülne be a {name} életéről szóló múzeumba?",
            "Which thing belongs in the museum about {name}?",
        ),
    ),
    question(
        "news",
        text(
            "Mivel kerülnél be a híradóba?",
            "What would get you on the evening news?",
        ),
        text(
            "Mivel kerülne be {name} a híradóba?",
            "What would get {name} on the evening news?",
        ),
    ),
    question(
        "invisible",
        text(
            "Mit csinálnál, ha egy óráig láthatatlan lennél?",
            "What would you do if you were invisible for an hour?",
        ),
        text(
            "Mit csinálna {name}, ha egy óráig láthatatlan lenne?",
            "What would {name} do if invisible for an hour?",
        ),
    ),
    question(
        "combo",
        text(
            "Melyik ételpárosításodtól borzad el mindenki?",
            "Which food combination of yours horrifies everybody?",
        ),
        text(
            "Melyik ételpárosítást szereti csak {name}?",
            "Which food combination does only {name} like?",
        ),
        text(
            "Isteni párosítás, mindenki kóstolja meg: {answer}.",
            "A heavenly combination, all should try it: {answer}.",
        ),
    ),
    question(
        "law",
        text(
            "Milyen törvényt hoznál holnap reggel?",
            "Which law would you pass tomorrow morning?",
        ),
        text(
            "Milyen törvényt hozna {name} holnap reggel?",
            "Which law would {name} pass tomorrow morning?",
        ),
        text(
            "Ezt holnaptól törvénybe kell foglalni: {answer}.",
            "This must become a law tomorrow: {answer}.",
        ),
    ),
    question(
        "record",
        text(
            "Miben lennél világrekorder?",
            "What could you hold a world record in?",
        ),
        text(
            "Miben lenne világrekorder {name}?",
            "What could {name} hold a world record in?",
        ),
    ),
    question(
        "dinner",
        text(
            "Kivel vacsoráznál, ha bárkit meghívhatnál a történelemből?",
            "Whom from all of history would you invite to dinner?",
        ),
        text(
            "Kit hívna meg vacsorára {name} a történelemből?",
            "Whom from all of history would {name} invite to dinner?",
        ),
    ),
    question(
        "useless",
        text(
            "Milyen haszontalan dolgot tudsz fejből?",
            "Which useless thing do you know by heart?",
        ),
        text(
            "Milyen haszontalan dolgot tud fejből {name}?",
            "Which useless thing does {name} know by heart?",
        ),
    ),
    question(
        "robot",
        text(
            "Mit bíznál örökre egy robotra?",
            "What would you leave to a robot forever?",
        ),
        text(
            "Mit bízna örökre egy robotra {name}?",
            "What would {name} leave to a robot forever?",
        ),
    ),
    question(
        "villain",
        text(
            "Mi lenne a gonosz terved, ha filmbeli gonosz lennél?",
            "What would your evil plan be as a film villain?",
        ),
        text(
            "Mi lenne {name} gonosz terve egy filmben?",
            "What would {name}'s evil plan be in a film?",
        ),
    ),
)
