# Laboratório: Tempo e Estado Global em Sistemas Distribuídos

Este projeto implementa um laboratório completo sobre relógios físicos e lógicos em sistemas distribuídos, demonstrando os algoritmos de Lamport e Relógios Vetoriais.

## 📋 Pré-requisitos

- Java JDK 8 ou superior
- Conhecimento básico de:
  - Sockets UDP em Java
  - Threads e concorrência
  - Sistemas distribuídos

## 🎯 Objetivos do Laboratório

- Implementar e observar a diferença entre relógios físicos e lógicos
- Simular o algoritmo de relógio lógico de Lamport
- Implementar relógios vetoriais
- Compreender problemas de sincronização em sistemas distribuídos

## 📁 Estrutura do Projeto

```
DistributedClocksLab/
├── lab/
│   └── clocks/
│       ├── part1/          # Parte 1: Relógios Físicos
│       │   ├── Process.java
│       │   └── Simulation.java
│       ├── part2/          # Parte 2: Relógio Lógico de Lamport
│       │   ├── ProcessLamport.java
│       │   └── Simulation.java
│       └── part3/          # Parte 3: Relógios Vetoriais
│           ├── ProcessVectorClock.java
│           └── Simulation.java
└── README.md
```

## 🚀 Como Executar

### Compilação

Para cada parte, navegue até a pasta correspondente e compile:

```bash
# Parte 1: Relógios Físicos
cd lab/clocks/part1
javac *.java

# Parte 2: Relógio Lógico de Lamport
cd lab/clocks/part2
javac *.java

# Parte 3: Relógios Vetoriais
cd lab/clocks/part3
javac *.java
```

### Execução

Após compilar, execute a simulação:

```bash
# Parte 1
cd lab/clocks/part1
java Simulation

# Parte 2
cd lab/clocks/part2
java Simulation

# Parte 3
cd lab/clocks/part3
java Simulation
```

**Nota:** Cada parte usa portas UDP diferentes para evitar conflitos:
- Parte 1: portas 5001, 5002, 5003
- Parte 2: portas 6001, 6002, 6003
- Parte 3: portas 7001, 7002, 7003

## 📚 Descrição das Partes

### Parte 1: Relógios Físicos

**Objetivo:** Demonstrar que relógios físicos podem mostrar ordem aparentemente incorreta dos eventos.

**Conceitos:**
- Cada processo usa `System.currentTimeMillis()` como relógio físico
- Processos trocam mensagens via UDP
- Eventos são logados com timestamps físicos

**O que observar:**
- Timestamps físicos podem estar desordenados
- Um evento enviado pode ter timestamp maior que o recebimento
- Isso ocorre devido à falta de sincronização perfeita entre relógios

**Exemplo de saída:**
```
[Processo 1] ENVIO -> Processo 2 | Timestamp Fisico: 1768161556329 | Mensagem: MSG-1
[Processo 2] RECEBIMENTO <- Processo 1 | Timestamp Fisico: 1768161556328 | Mensagem: MSG-1
```
Observe: o recebimento tem timestamp menor que o envio (aparente inconsistência).

---

### Parte 2: Relógio Lógico de Lamport

**Objetivo:** Implementar o algoritmo de Lamport para garantir ordem causal dos eventos.

**Conceitos:**
- Cada processo mantém contador `L(p)` iniciado em 0
- **Regra 1:** Evento interno: `L(p)++`
- **Regra 2:** Envio: envia valor atual de `L(p)` junto com mensagem
- **Regra 3:** Recebimento: `L(p) = max(L(recebido), L(p)) + 1`

**O que observar:**
- Relógios lógicos sempre respeitam ordem causal
- Se evento A acontece antes de B, então `L(A) < L(B)`
- Comparar timestamps físicos (desordenados) vs. lógicos (ordenados)

**Exemplo de saída:**
```
[Processo 1] ENVIO -> Processo 2 | L(p)=5 | Timestamp Fisico: 1768161623035 | Mensagem: MSG-1
[Processo 2] RECEBIMENTO <- Processo 1 | L(recebido)=5 | L(p): 3 -> 6 | Timestamp Fisico: 1768161623077 | Mensagem: MSG-1
```
Observe: `L(p) = 5 (envio) < 6 (recebimento)` - ordem causal preservada!

---

### Parte 3: Relógios Vetoriais

**Objetivo:** Implementar relógios vetoriais para detectar concorrência entre eventos.

**Conceitos:**
- Cada processo mantém vetor `V[i]` de tamanho N (número de processos)
- **Regra 1:** Evento local: `V[i][i]++`
- **Regra 2:** Envio: envia cópia completa de `V[i]`
- **Regra 3:** Recepção: `V[i][j] = max(V[i][j], Vmsg[j])` para todo j, depois `V[i][i]++`

**O que observar:**
- Cada componente do vetor tem significado específico
- `V[i][i]`: eventos próprios do processo i
- `V[i][j]`: conhecimento do processo i sobre eventos do processo j
- Permite detectar se dois eventos são concorrentes

**Exemplo de saída:**
```
[Processo 1] ENVIO -> Processo 2 | Vetor: [2, 3, 1] | Mensagem: MSG-1
[Processo 2] RECEBIMENTO <- Processo 1 | Vetor recebido: [2, 3, 1] | Vetor: [0, 0, 0] -> [2, 3, 2] | Mensagem: MSG-1
```
Observe: o vetor mostra conhecimento completo sobre eventos de todos os processos.

---

## 📊 Comparação entre as Partes

| Aspecto | Parte 1 (Físico) | Parte 2 (Lamport) | Parte 3 (Vetorial) |
|---------|------------------|-------------------|-------------------|
| **Tipo de Relógio** | Timestamp físico | Contador único | Vetor de N contadores |
| **Ordenação** | Pode estar incorreta | Sempre causal | Sempre causal |
| **Detecta Concorrência** | ❌ Não | ❌ Não | ✅ Sim |
| **Complexidade** | O(1) | O(1) | O(N) |
| **Tamanho Mensagem** | Pequeno | Médio | Grande |

