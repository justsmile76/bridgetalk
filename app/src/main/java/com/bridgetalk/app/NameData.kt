package com.bridgetalk.app

/**
 * Dil başına isim kuralları (veri). Yeni dil eklemek = yeni bir sabit + NameDetector'daki haritaya satır.
 * Bölümler: [ambiguous] hem isim hem sözcük olanlar, [name_before] öncesinde gelince isim yapanlar,
 * [word_before] öncesinde gelince sözcük yapanlar, [suffixes] sözcüğe eklenebilen ekler,
 * [verbs] bilinen fiiller (EN), [verb_regex] sonlu fiil kalıbı (TR), [collocation] "sözcük: sonraki-önek" -> sözcük.
 */
object NameData {
    val TR = """
[ambiguous]
barış özgür yağmur umut deniz ceren derya sevgi
[name_before]
arkadaşım arkadaşımız abim abla ablam kardeşim dayım amcam halam teyzem kuzenim komşum öğretmenim bey hanım sayın adım adı ismi adlı isimli merhaba selam günaydın hey
[word_before]
bir bu şu o her hiç büyük küçük güzel kötü yeni eski çok az dünya
[suffixes]
a e ı i u ü ya ye yı yi yu yü nın nin nun nün ın in un ün da de ta te dan den tan ten la le yla yle ım im um üm m lar ler
[verb_regex]
.*(yor(um|sun|uz|sunuz|lar)?|(d|t)[ıiuü](m|n|k|nız|niz|nuz|nüz|lar|ler)?|m[ıiuü]ş(tır|tı|ti)?|(acak|ecek)(ım|im|sın|sin|ız|iz|sınız|siniz|lar|ler)?)
[collocation]
yağmur: yağ
barış: ist sağla anlaşma
umut: et ver kes bağla
özgür: ol bırak
deniz: kenar
"""

    val EN = """
[ambiguous]
hope grace joy rose summer april june faith dawn amber ivy
[name_before]
friend named called name mr mrs ms dr miss sister brother uncle aunt cousin neighbor teacher mom dad hi hello hey dear
[word_before]
the a an my your his her our their this that some any no of with great good little big new old true false
[suffixes]
s
[verbs]
is was are were went goes go came comes said says has had have likes wants works lives loves lost arrived left
[collocation]
hope: for that
grace: period
joy: of
"""
}
