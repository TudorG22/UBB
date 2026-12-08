from random import choices, random
from math import log
from matplotlib.pyplot import hist, bar, legend, grid, show


def my_rand_vals(x, p, N):
    valori = []
    for _ in range(N):
        u = random()
        suma = 0
        for valoare, probabilitate in zip(x, p):
            suma += probabilitate
            if u <= suma:
                valori.append(valoare)
                break
    return valori


# Aplicatia 1
x = [1, 2, 3, 4]
p = [0.2, 0.3, 0.4, 0.1]
N = 5000

data1 = choices(x, weights=p, k=N)
data2 = my_rand_vals(x, p, N)
bins = [0.5, 1.5, 2.5, 3.5, 4.5]

hist(data1, bins=bins, density=True, alpha=0.5, label='choices')
hist(data2, bins=bins, density=True, alpha=0.5, label='my_rand_vals')
legend()
grid()
show()


# Aplicatia 2: X are distributie geometrica cu p = 0.1,
# numarand incercarile nereusite inainte de prima reusita
data = [int(log(1 - random()) / log(0.9)) for _ in range(N)]

valori = range(21)
hist(data, bins=[k - 0.5 for k in range(22)], weights=[1/N] * N,
     alpha=0.5, label='simulare')
bar(valori, [0.1 * 0.9**k for k in valori], alpha=0.5,
    label='probabilitati teoretice')
legend()
grid()
show()
