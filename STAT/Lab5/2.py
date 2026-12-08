from random import random
from math import log, exp
from matplotlib.pyplot import hist, plot, xticks, legend, grid, show
from scipy.stats import expon


def my_rand_exp(a, N):
    return [-log(1 - random()) / a for _ in range(N)]


# Aplicatia 3
a = 1 / 12
N = 5000
data1 = my_rand_exp(a, N)
data2 = expon.rvs(scale=1/a, size=N)

hist(data1, bins=12, density=True, range=(0, 60), alpha=0.5,
     label='my_rand_exp')
hist(data2, bins=12, density=True, range=(0, 60), alpha=0.5,
     label='expon.rvs')
x = range(61)
plot(x, expon.pdf(x, loc=0, scale=1/a), 'r-', label='densitatea')
xticks(range(0, 61, 5))
legend()
grid()
show()

print('P(T >= 5) estimata:', sum(t >= 5 for t in data1) / N)
print('P(T >= 5) teoretica:', exp(-a * 5))
