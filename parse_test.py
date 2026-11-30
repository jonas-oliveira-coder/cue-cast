import re

# Vamos ver onde quebra:
# Linha 576 a 909 em JavaVersion.java:
# O código estava fazendo:
# Integer.parseInt(val)
# e capturou NumberFormatException!
