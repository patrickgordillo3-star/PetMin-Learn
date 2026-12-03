"""Build the reviewed, deterministic source bank; no network or production database access."""
import hashlib
import json
import random
from collections import Counter
from pathlib import Path

OUTPUT = Path(__file__).resolve().parents[2] / 'build/learn-completion/src/main/resources/catalog/complete-v1.json'
ROWS = []

def question(topic, subtopic, prompt, answer, distractors, explanation, course='Inglés Básico', skill='vocabulary', evidence=None):
    normalized = lambda s: ' '.join(s.casefold().split())
    choices = [answer]
    for value in distractors:
        if normalized(value) not in {normalized(v) for v in choices}:
            choices.append(value)
        if len(choices) == 4:
            break
    assert len(choices) == 4, (prompt, choices)
    seed = int(hashlib.sha256(prompt.encode()).hexdigest(), 16)
    random.Random(seed).shuffle(choices)
    row = dict(course=course, topic=topic, subtopic=subtopic, prompt=prompt, options=choices,
               correctAnswer=choices.index(answer), answer=answer, explanation=explanation, skill=skill)
    if evidence: row['evidence'] = evidence
    ROWS.append(row)

def lexicon(raw):
    return [line.split('|') for line in raw.strip().splitlines()]

ANIMALS = lexicon('''dog|perro|dogs
cat|gato|cats
bird|pájaro|birds
horse|caballo|horses
cow|vaca|cows
pig|cerdo|pigs
sheep|oveja|sheep
goat|cabra|goats
duck|pato|ducks
hen|gallina|hens
rabbit|conejo|rabbits
mouse|ratón|mice
lion|león|lions
tiger|tigre|tigers
bear|oso|bears
elephant|elefante|elephants
giraffe|jirafa|giraffes
monkey|mono|monkeys
zebra|cebra|zebras
wolf|lobo|wolves
fox|zorro|foxes
deer|ciervo|deer
snake|serpiente|snakes
turtle|tortuga|turtles
frog|rana|frogs
fish|pez|fish
shark|tiburón|sharks
whale|ballena|whales
dolphin|delfín|dolphins
butterfly|mariposa|butterflies''')
OBJECTS = lexicon('''book|libro|books
notebook|cuaderno|notebooks
pencil|lápiz|pencils
pen|bolígrafo|pens
ruler|regla|rulers
eraser|borrador|erasers
sharpener|sacapuntas|sharpeners
desk|pupitre|desks
chair|silla|chairs
backpack|mochila|backpacks
folder|carpeta|folders
crayon|crayón|crayons
marker|marcador|markers
paintbrush|pincel|paintbrushes
whiteboard|pizarra blanca|whiteboards
blackboard|pizarra negra|blackboards
calculator|calculadora|calculators
dictionary|diccionario|dictionaries
map|mapa|maps
globe|globo terráqueo|globes
clock|reloj|clocks
computer|computadora|computers
tablet|tableta|tablets
lunchbox|lonchera|lunchboxes
bottle|botella|bottles
stapler|engrapadora|staplers
paper clip|clip sujetapapeles|paper clips
glue stick|pegamento en barra|glue sticks
lamp|lámpara|lamps
sticker|pegatina|stickers''')

def vocabulary_bank(topic, words):
    for en, es, plural in words:
        other = [w for w in words if w[0] != en and w[1] != es]
        question(topic, 'Vocabulario básico', f'¿Qué palabra inglesa significa «{es}»?', en, [w[0] for w in other], f'«{en}» significa «{es}».')
        question(topic, 'Reconocer significados', f'¿Qué significa la palabra inglesa «{en}»?', es, [w[1] for w in other], f'La traducción de «{en}» es «{es}».')
        question(topic, 'Lectura de frases', f'Lee: «I can see the {en}.» ¿A qué se refiere «{en}»?', es, [w[1] for w in reversed(other)], f'En esta frase, «{en}» se refiere a «{es}».')
        question(topic, 'Completar frases', f'Completa con la palabra que significa «{es}»: «Look at the ___.»', en, [w[0] for w in reversed(other)], f'Para mencionar «{es}» se utiliza «{en}».')
        question(topic, 'Singular y plural', f'¿Cuál es el plural de «{en}» en inglés?', plural, [w[2] for w in other], f'El singular es «{en}» y el plural es «{plural}».', skill='plural')

COLORS = lexicon('''red|rojo
blue|azul
green|verde
yellow|amarillo
orange|anaranjado
purple|morado
pink|rosado
brown|marrón
black|negro
white|blanco
gray|gris
gold|dorado''')

def color_bank():
    topic='Colores'
    for en,es in COLORS:
        other=[w for w in COLORS if w[0]!=en]
        question(topic,'Vocabulario básico',f'¿Cómo se escribe «{es}» en inglés?',en,[w[0] for w in other],f'«{es}» se escribe «{en}».')
        question(topic,'Vocabulario básico',f'¿Qué color significa «{en}»?',es,[w[1] for w in other],f'«{en}» significa «{es}».')
    for i in range(6):
        en,es=COLORS[i]
        question(topic,'Vocabulario básico',f'Elige la escritura correcta del color «{es}».',en,[en[::-1],en+'e',en[1:]+en[0]],f'La forma correcta es «{en}».',skill='spelling')
    objects=['ball','book','pencil','box','bag','cup','chair','kite','hat','shirt']
    for i in range(30):
        en,es=COLORS[i%12];obj=objects[i//3]
        other=[w[1] for w in COLORS if w[0]!=en]
        question(topic,'Colores en frases',f'Lee: «The {obj} is {en}.» ¿Qué color se menciona?',es,other,f'La frase indica el color «{en}», que significa «{es}».')
        en2,es2=COLORS[(i%12+1+i//12)%12]
        question(topic,'Combinar colores',f'¿Qué combinación traduce «{en} and {en2}», en ese orden?',f'{es} y {es2}',[f'{es2} y {es}',f'{es} y {COLORS[(i+5)%12][1]}',f'{COLORS[(i+7)%12][1]} y {es2}',f'{COLORS[(i+8)%12][1]} y {COLORS[(i+9)%12][1]}'],f'«{en}» es «{es}» y «{en2}» es «{es2}»; el orden se conserva.')
        verb=['Choose','Find','Point to'][i//10]
        question(topic,'Seguir instrucciones',f'Lee la instrucción: «{verb} the {en} {obj}.» ¿Qué color debes buscar?',es,other,f'El color pedido es «{en}»: «{es}».')
        selected=[COLORS[(i+j)%12] for j in (0,1+i//12,4+i//12)]
        absent=COLORS[(i+9)%12]
        text=', '.join(v[0] for v in selected)
        question(topic,'Comparar y descartar',f'En la lista «{text}», ¿cuál de estos colores NO aparece?',absent[1],[v[1] for v in selected],f'La lista contiene {", ".join(v[1] for v in selected)}; no contiene «{absent[1]}».')

ONES=['zero','one','two','three','four','five','six','seven','eight','nine','ten','eleven','twelve','thirteen','fourteen','fifteen','sixteen','seventeen','eighteen','nineteen']
TENS={20:'twenty',30:'thirty',40:'forty',50:'fifty',60:'sixty',70:'seventy',80:'eighty',90:'ninety',100:'one hundred'}
def number_word(n):
    return ONES[n] if n<20 else TENS[n] if n in TENS else TENS[n//10*10]+'-'+ONES[n%10]
def numeric_choices(n):
    return [str(v) for v in (n+1,n+2,n+3,n-1,n-2) if v>=0 and v!=n]
def number_bank():
    for i in range(30):
        n=i;question('Números','Del cero al veintinueve',f'¿Qué número representa «{number_word(n)}»?',str(n),numeric_choices(n),f'«{number_word(n)}» representa {n}.')
        n=30+i;question('Números','Decenas y unidades',f'¿Cómo se escribe {n} en inglés?',number_word(n),[number_word(n+d) for d in (1,2,3)],f'{n} se escribe «{number_word(n)}».')
        n=60+i;question('Números','Leer cantidades',f'El letrero muestra «{number_word(n)}». ¿Qué cifra corresponde?',str(n),numeric_choices(n),f'La palabra «{number_word(n)}» corresponde a {n}.')
        n=1+i*3;question('Números','Orden numérico',f'¿Qué número viene después de «{number_word(n)}»?',number_word(n+1),[number_word(v) for v in (n,n+2,n+3)],f'Después de {n} viene {n+1}, que se escribe «{number_word(n+1)}».',skill='number-successor',evidence={'n':n})
        a=i%10+1;b=i//10+2;n=a+b
        question('Números','Contar en inglés',f'En un ejercicio hay {a} fichas y se añaden {b}. ¿Cómo se escribe el total en inglés?',number_word(n),[number_word(n+d) for d in (1,2,3)],f'{a} + {b} = {n}; el total se escribe «{number_word(n)}».',skill='count',evidence={'a':a,'b':b})

VERBS=lexicon('''eat|comer|eats|We eat lunch.
drink|beber|drinks|We drink water.
read|leer|reads|We read books.
write|escribir|writes|We write stories.
run|correr|runs|We run in the park.
walk|caminar|walks|We walk to school.
jump|saltar|jumps|We jump over a rope.
play|jugar|plays|We play soccer.
sleep|dormir|sleeps|We sleep at night.
cook|cocinar|cooks|We cook with an adult.
clean|limpiar|cleans|We clean the table.
draw|dibujar|draws|We draw pictures.
sing|cantar|sings|We sing songs.
dance|bailar|dances|We dance to music.
swim|nadar|swims|We swim with supervision.
listen|escuchar|listens|We listen to music.
watch|mirar|watches|We watch a video.
open|abrir|opens|We open the door.
close|cerrar|closes|We close the window.
help|ayudar|helps|We help our friends.
study|estudiar|studies|We study English.
learn|aprender|learns|We learn new words.
teach|enseñar|teaches|We teach a game.
speak|hablar|speaks|We speak clearly.
work|trabajar|works|We work as a team.
smile|sonreír|smiles|We smile at our friends.
cry|llorar|cries|We cry when we feel sad.
sit|sentarse|sits|We sit on chairs.
stand|estar de pie|stands|We stand in a line.
climb|trepar|climbs|We climb on a safe play structure.''')
def verb_bank():
    for en,es,third,sentence in VERBS:
        other=[v for v in VERBS if v[0]!=en]
        question('Verbos básicos','Vocabulario básico',f'¿Qué verbo inglés significa «{es}»?',en,[v[0] for v in other],f'«{en}» significa «{es}».')
        question('Verbos básicos','Comprender acciones',f'¿Qué acción indica el verbo «{en}»?',es,[v[1] for v in other],f'El verbo «{en}» expresa la acción de «{es}».')
        question('Verbos básicos','Acciones en contexto',f'Lee: «{sentence}» ¿Qué acción expresa «{en}»?',es,[v[1] for v in reversed(other)],f'En esta oración, «{en}» significa «{es}».')
        cloze=sentence.replace(' '+en+' ',' ___ ',1)
        question('Verbos básicos','Completar acciones',f'Completa con el verbo que significa «{es}»: «{cloze}»',en,[v[0] for v in reversed(other)],f'La oración completa es «{sentence}».')
        question('Verbos básicos','He y she',f'En presente simple, completa: «She ___». Verbo indicado: «{en}».',third,[v[2] for v in other],f'Con «she», la forma de «{en}» es «{third}».',skill='third-person')

def arithmetic_bank():
    course='Razonamiento Matemático (RM)';topic='Aritmética'
    for i in range(30):
        a=3+i;b=2+(i*7)%27;n=a+b
        question(topic,'Sumas',f'¿Cuánto es {a} + {b}?',str(n),numeric_choices(n),f'Al sumar {a} y {b} se obtiene {n}.',course,'addition',{'a':a,'b':b})
        a=20+i*2;b=1+(i*3)%19;n=a-b
        question(topic,'Restas',f'¿Cuánto es {a} − {b}?',str(n),numeric_choices(n),f'Al quitar {b} a {a}, quedan {n}.',course,'subtraction',{'a':a,'b':b})
        a=2+i//8;b=2+i%8;n=a*b
        question(topic,'Multiplicaciones',f'¿Cuánto es {a} × {b}?',str(n),numeric_choices(n),f'{a} grupos de {b} suman {n}.',course,'multiplication',{'a':a,'b':b})
        b=2+i//10;n=1+i%10;a=b*n
        question(topic,'Divisiones exactas',f'Reparte {a} fichas en {b} grupos iguales. ¿Cuántas fichas quedan en cada grupo?',str(n),numeric_choices(n),f'{a} ÷ {b} = {n}; cada grupo recibe {n} fichas.',course,'division',{'a':a,'b':b})
        a=12+i;b=2+i%9;add=i%2==0;n=a+b if add else a-b
        prompt=f'En una actividad hay {a} tarjetas. '+(f'Se añaden {b} tarjetas. ¿Cuántas hay ahora?' if add else f'Se retiran {b} tarjetas. ¿Cuántas quedan?')
        question(topic,'Problemas de un paso',prompt,str(n),numeric_choices(n),f'La operación es {a} {"+" if add else "−"} {b} = {n}.',course,'addition' if add else 'subtraction',{'a':a,'b':b})

def write_bank():
    counts=Counter((r['course'],r['topic']) for r in ROWS)
    assert len(counts)==11 and set(counts.values())=={150},counts
    assert len({r['prompt'].casefold() for r in ROWS})==len(ROWS),'Repeated prompts'
    for r in ROWS:
        assert len(r['prompt'])<=500 and all(0<len(s)<=250 for s in r['options']), r
        assert len({s.strip().casefold() for s in r['options']})==4 and r['options'][r['correctAnswer']]==r['answer'],r
        if r['skill'] in ('addition','subtraction','multiplication','division'):
            a,b=r['evidence']['a'],r['evidence']['b'];expected={'addition':a+b,'subtraction':a-b,'multiplication':a*b,'division':a/b}[r['skill']]
            assert int(r['answer'])==expected,r
    OUTPUT.parent.mkdir(parents=True,exist_ok=True)
    OUTPUT.write_text(json.dumps({'version':'complete-catalog-v1','questions':ROWS},ensure_ascii=False,indent=2),encoding='utf-8')
    print(json.dumps({'questions':len(ROWS),'topics':dict((k[1],v) for k,v in counts.items())},ensure_ascii=False))

if __name__=='__main__':
    import argparse
    parser=argparse.ArgumentParser()
    parser.add_argument('--output',type=Path)
    args=parser.parse_args()
    if args.output: OUTPUT=args.output.resolve()
    vocabulary_bank('Animales',ANIMALS)
    vocabulary_bank('Objetos escolares',OBJECTS)
    color_bank();number_bank();verb_bank();arithmetic_bank()
    # Additional authored language and reading sections are loaded here.
    from complete_catalog_language import add_language_sections
    add_language_sections(question,lexicon)
    write_bank()
