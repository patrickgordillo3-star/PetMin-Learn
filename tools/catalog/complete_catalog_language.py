"""Authored vocabulary, grammar patterns and short readings for the catalog builder."""
def add_language_sections(q, lexicon):
    greetings=lexicon('''Hello.|Hola.|saludar|Hello.
Goodbye.|Adiós.|despedirse|Goodbye.
Good morning.|Buenos días.|saludar por la mañana|Good morning.
Good afternoon.|Buenas tardes.|saludar por la tarde|Good afternoon.
Good evening.|Buenas noches al llegar.|saludar al llegar por la noche|Good evening.
Good night.|Buenas noches al despedirse o ir a dormir.|despedirse antes de dormir|Good night.
Please.|Por favor.|pedir con cortesía|Of course.
Thank you.|Gracias.|agradecer|You're welcome.
You're welcome.|De nada.|responder a un agradecimiento|Thank you.
I'm sorry.|Lo siento.|disculparse|It's okay.
Excuse me.|Disculpe.|llamar la atención con cortesía|Yes?
See you later.|Nos vemos más tarde.|despedirse hasta más tarde|See you later.
See you tomorrow.|Nos vemos mañana.|despedirse hasta mañana|See you tomorrow.
Welcome!|¡Bienvenido!|dar la bienvenida|Thank you.
How are you?|¿Cómo estás?|preguntar cómo está alguien|I'm fine.
I'm fine.|Estoy bien.|decir cómo se encuentra uno|That's good.
What's your name?|¿Cómo te llamas?|preguntar el nombre|My name is Ana.
My name is Ana.|Me llamo Ana.|presentarse por el nombre|Nice to meet you.
Nice to meet you.|Encantado de conocerte.|expresar gusto al conocer a alguien|Nice to meet you too.
Have a nice day.|Que tengas un buen día.|desear un buen día|Thank you.
Take care.|Cuídate.|desear que alguien se cuide|You too.
Good luck!|¡Buena suerte!|desear suerte|Thank you.
Happy birthday!|¡Feliz cumpleaños!|felicitar por un cumpleaños|Thank you.
Congratulations!|¡Felicitaciones!|felicitar por un logro|Thank you.
How old are you?|¿Cuántos años tienes?|preguntar la edad|I'm eight years old.
I'm eight years old.|Tengo ocho años.|decir la edad|Thank you.
Where are you from?|¿De dónde eres?|preguntar el lugar de origen|I'm from Peru.
I'm from Peru.|Soy de Perú.|decir el lugar de origen|Nice to meet you.
Can you help me?|¿Puedes ayudarme?|pedir ayuda|Of course.
Of course.|Por supuesto.|aceptar con disposición|Thank you.''')
    functions=[v[2] for v in greetings]
    def function_choices(current):
        def group(value):
            if value.startswith('saludar') or value in ('dar la bienvenida','expresar gusto al conocer a alguien'): return 'greeting'
            if value.startswith('despedirse'): return 'farewell'
            return value
        return [v for v in functions if group(v)!=group(current)]
    for en,es,function,reply in greetings:
        others=[v for v in greetings if v[0]!=en and v[1]!=es]
        q('Saludos','Vocabulario básico',f'¿Qué significa la expresión «{en}»?',es,[v[1] for v in others],f'«{en}» se utiliza para decir «{es}».')
        q('Saludos','Expresiones de cortesía',f'Elige la expresión inglesa que traduce «{es}».',en,[v[0] for v in reversed(others)],f'La expresión correspondiente es «{en}».')
        q('Saludos','Intención del mensaje',f'¿Qué intención expresa «{en}»?',function,function_choices(function),f'Esta expresión se usa para {function}.')
        # Distractors change the meaning, rather than presenting valid spelling variants.
        q('Saludos','Reconocer mensajes',f'Una tarjeta dice «{en}». Selecciona su significado en español.',es,[v[1] for v in reversed(others)],f'El mensaje de la tarjeta significa «{es}».')
        q('Saludos','Diálogos breves',f'Lee el diálogo. A: «{en}» B: «{reply}» ¿Qué expresa el mensaje de A?',function,list(reversed(function_choices(function))),f'En este diálogo, A usa «{en}» para {function}.')

    family=lexicon('''mother|madre
father|padre
sister|hermana
brother|hermano
grandmother|abuela
grandfather|abuelo
aunt|tía
uncle|tío
cousin|primo o prima
son|hijo
daughter|hija
parents|madre y padre
grandparents|abuela y abuelo
family|familia
twins|gemelos o mellizos
niece|sobrina
nephew|sobrino
husband|esposo
wife|esposa
baby|bebé''')
    for en,es in family:
        other=[v for v in family if v[0]!=en]
        q('Familia','Vocabulario básico',f'¿Qué palabra inglesa corresponde a «{es}»?',en,[v[0] for v in other],f'«{en}» significa «{es}».')
        q('Familia','Comprender parentescos',f'En vocabulario familiar, ¿qué significa «{en}»?',es,[v[1] for v in other],f'El parentesco o término familiar es «{es}».')
        q('Familia','Familia en frases',f'Lee: «This is my {en}.» ¿Qué término familiar aparece?',es,[v[1] for v in reversed(other)],f'La palabra «{en}» significa «{es}».')
        phrase=f'my {en}'
        possessive={'parents':'mis padres','grandparents':'mis abuelos','twins':'mis gemelos o mellizos','cousin':'mi primo o mi prima'}.get(en,'mi '+es)
        q('Familia','Traducir expresiones',f'¿Qué expresión corresponde a «{possessive}»?',phrase,[f'my {v[0]}' for v in other],f'La expresión «{phrase}» significa «{possessive}».')
        q('Familia','Leer presentaciones',f'En la presentación «Meet my {en}», ¿a qué se refiere la palabra «{en}»?',es,[v[1] for v in other[3:]+other[:3]],f'En esta presentación se usa el término «{en}»: «{es}».')
    from itertools import permutations
    trees=[('FFMFM',[('A','B'),('A','C'),('B','D'),('C','E')]),
           ('MMFMF',[('A','B'),('A','C'),('B','D'),('C','E')]),
           ('FMFMF',[('A','C'),('B','C'),('A','D'),('B','D'),('D','E')]),
           ('FFMFM',[('A','B'),('B','C'),('C','D'),('B','E')]),
           ('FFMFMFM',[('A','B'),('A','C'),('B','D'),('B','E'),('C','F'),('C','G')])]
    for version,(sex,edges) in enumerate(trees):
        genders={chr(65+i):s for i,s in enumerate(sex)}
        parents=lambda child:{a for a,b in edges if b==child}
        sibling=lambda a,b:a!=b and bool(parents(a)&parents(b))
        def relation(a,b):
            female=genders[a]=='F'
            if (a,b) in edges:return 'mother' if female else 'father'
            if (b,a) in edges:return 'daughter' if female else 'son'
            if sibling(a,b):return 'sister' if female else 'brother'
            if any((a,p) in edges for p in parents(b)):return 'grandmother' if female else 'grandfather'
            if any((b,p) in edges for p in parents(a)):return 'granddaughter' if female else 'grandson'
            if any(sibling(a,p) for p in parents(b)):return 'aunt' if female else 'uncle'
            if any(sibling(b,p) for p in parents(a)):return 'niece' if female else 'nephew'
            if any(sibling(p,r) for p in parents(a) for r in parents(b)):return 'cousin'
        diagram=' '.join(f'{a} es {"la madre" if genders[a]=="F" else "el padre"} de {b}.' for a,b in edges)
        # State children's gender explicitly, rather than deriving it from an identifier.
        gender_note='Personas: '+', '.join(f'{a} ({"mujer" if genders[a]=="F" else "varón"})' for a in genders)+'. '
        candidates=[(a,b,relation(a,b)) for a,b in permutations(genders,2) if relation(a,b)]
        import random
        random.Random(700+version).shuffle(candidates)
        for a,b,answer in candidates[:10]:
            prompt=gender_note+diagram+f' Respecto de {b}, ¿qué parentesco tiene {a} en inglés?'
            meaning=dict((en,es) for en,es in family)|{'granddaughter':'nieta','grandson':'nieto'}
            q('Familia','Interpretar relaciones',prompt,answer,[v[0] for v in family if v[0]!=answer],f'Según el esquema, {a} es {meaning[answer]} de {b}; en inglés se dice «{answer}».',skill='family-relations',evidence={'edges':edges,'person':a,'relative':b,'genders':genders})

    subjects=[('I','am',"I'm"),('you','are',"you're"),('he','is',"he's"),('she','is',"she's"),('it','is',"it's"),('we','are',"we're"),('they','are',"they're")]
    predicates=['happy','ready','tired','kind','busy']
    for i in range(30):
        subject,verb,short=subjects[i%7];predicate=predicates[i//7]
        capital=subject if subject=='I' else subject.capitalize()
        q('Verbo to be','Formas básicas',f'Completa en presente: «{capital} ___ {predicate}.»',verb,['am','is','are','be'],f'Con «{subject}» corresponde «{verb}»: {capital} {verb} {predicate}.',skill='to-be')
        q('Verbo to be','Oraciones negativas',f'Completa la negación: «{capital} ___ {predicate}.»',verb+' not',['am not','is not','are not','not is'],f'La negación es «{capital} {verb} not {predicate}».',skill='to-be-negative')
        q('Verbo to be','Formar preguntas',f'Completa la pregunta: «___ {subject} {predicate}?»',verb.capitalize(),['Am','Is','Are','Be'],f'La pregunta se forma anteponiendo «{verb}» al sujeto «{subject}».',skill='to-be-question')
        response_subject='I' if subject=='you' else 'you' if subject=='I' else subject
        response_verb='am' if response_subject=='I' else 'is' if response_subject in ('he','she','it') else 'are'
        answer=f'Yes, {response_subject} {response_verb}.'
        q('Verbo to be','Respuestas cortas',f'Pregunta: «{verb.capitalize()} {subject} {predicate}?» Elige la respuesta afirmativa corta con «{response_subject}».',answer,[f'Yes, {response_subject} {v}.' for v in ('am','is','are','be') if v!=response_verb],f'Con «{response_subject}» se utiliza «{response_verb}»: «{answer}».',skill='short-answer')
        answer=f'{short if subject=="I" else short.capitalize()} {predicate}.'
        q('Verbo to be','Contracciones',f'Elige la contracción de «{capital} {verb} {predicate}.»',answer,[f'{v[2] if v[0]=="I" else v[2].capitalize()} {predicate}.' for v in subjects if v[0]!=subject],f'«{subject} {verb}» se contrae como «{short}».',skill='contraction')

    sentences=lexicon('''I|read a book|Yo leo un libro.|leo un libro
You|drink water|Tú bebes agua.|bebes agua
He|plays soccer|Él juega fútbol.|juega fútbol
She|writes a story|Ella escribe una historia.|escribe una historia
We|draw stars|Nosotros dibujamos estrellas.|dibujamos estrellas
They|sing a song|Ellos cantan una canción.|cantan una canción
I|eat an apple|Yo como una manzana.|como una manzana
You|open the door|Tú abres la puerta.|abres la puerta
He|closes the window|Él cierra la ventana.|cierra la ventana
She|reads a letter|Ella lee una carta.|lee una carta
We|play a game|Nosotros jugamos un juego.|jugamos un juego
They|walk to school|Ellos caminan a la escuela.|caminan a la escuela
I|write my name|Yo escribo mi nombre.|escribo mi nombre
You|help a friend|Tú ayudas a un amigo.|ayudas a un amigo
He|draws a tree|Él dibuja un árbol.|dibuja un árbol
She|sings a song|Ella canta una canción.|canta una canción
We|read stories|Nosotros leemos historias.|leemos historias
They|drink milk|Ellos beben leche.|beben leche
I|close my book|Yo cierro mi libro.|cierro mi libro
You|clean the table|Tú limpias la mesa.|limpias la mesa
He|eats a banana|Él come un plátano.|come un plátano
She|opens her bag|Ella abre su bolso.|abre su bolso
We|write letters|Nosotros escribimos cartas.|escribimos cartas
They|draw flowers|Ellos dibujan flores.|dibujan flores
I|play chess|Yo juego ajedrez.|juego ajedrez
You|read a poem|Tú lees un poema.|lees un poema
He|helps his sister|Él ayuda a su hermana.|ayuda a su hermana
She|drinks juice|Ella bebe jugo.|bebe jugo
We|clean the classroom|Nosotros limpiamos el aula.|limpiamos el aula
They|play basketball|Ellos juegan baloncesto.|juegan baloncesto''')
    subject_es={'I':'Yo','You':'Tú','He':'Él','She':'Ella','We':'Nosotros','They':'Ellos'}
    for subject,action,spanish,action_es in sentences:
        full=f'{subject} {action}.';other=[s for s in sentences if s[2]!=spanish]
        q('Oraciones sencillas','Comprender oraciones',f'¿Qué significa «{full}»?',spanish,[s[2] for s in other],f'La traducción es «{spanish}».')
        q('Oraciones sencillas','Traducir mensajes',f'¿Qué oración inglesa corresponde a «{spanish}»?',full,[f'{s[0]} {s[1]}.' for s in reversed(other)],f'El mensaje se expresa como «{full}».')
        q('Oraciones sencillas','Identificar sujetos',f'En «{full}», ¿quién realiza la acción?',subject_es[subject],list(subject_es.values()),f'El sujeto es «{subject}», que significa «{subject_es[subject]}».')
        q('Oraciones sencillas','Pronombres',f'Completa la traducción de «{spanish}»: «___ {action}.»',subject,list(subject_es),f'El pronombre que corresponde a «{subject_es[subject]}» es «{subject}».')
        q('Oraciones sencillas','Acciones del mensaje',f'Lee: «{full}» ¿Qué acción se describe?',action_es,[s[3] for s in other],f'La acción descrita es «{action_es}».')

    from complete_catalog_readings import add_readings
    add_readings(q)
