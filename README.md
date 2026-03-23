# PDV — Sistema de Ponto de Venda (JavaFX + SQLite)

Sistema desktop completo de Ponto de Venda desenvolvido em **JavaFX 17** com banco de dados **SQLite embutido** — nenhum servidor externo necessário.

---

## ✅ Funcionalidades

| Módulo | Funcionalidades |
|--------|----------------|
| **Venda (PDV)** | Busca por código/nome, adição/remoção de itens, cálculo automático, desconto, múltiplas formas de pagamento, troco |
| **Produtos** | Cadastro completo, edição, inativação, busca, categorias, marcas, subcategorias |
| **Clientes** | Cadastro com CPF/CNPJ, endereço, histórico de compras |
| **Estoque** | Baixa automática na venda, entrada manual, alerta de estoque mínimo |
| **Dashboard** | Métricas de vendas, produtos, clientes, gráficos |
| **Relatórios** | Vendas totais, nível de estoque, lucro bruto, financeiro, PDF exportável |
| **Usuários** | Admin e Vendedor, autenticação básica |

---

## 🚀 Como Executar

### Pré-requisitos
- **Java 17+** (JDK ou JRE)
- **Maven 3.8+**

### Execução
```bash
# Clone e entre na pasta
git clone <url> && cd pdv-javafx

# Executar direto
mvn javafx:run

# Compilar e gerar JAR
mvn clean package
java -jar target/pdv-javafx-1.0.0.jar
```

O banco de dados **`pdv.db`** é criado automaticamente na pasta onde a aplicação é executada.  
Os logs ficam em **`logs/pdv.log`**.

### Usuários padrão (criados automaticamente)
| Login | Senha | Perfil |
|-------|-------|--------|
| `admin` | `admin123` | Administrador |
| `vendedor` | `123456` | Vendedor |

---

## 🏗️ Arquitetura

```
src/main/java/br/com/pdv/
├── application/     ← Entry point (PDVApplication.java)
├── controller/      ← Controllers JavaFX (MainController, DashboardController, ...)
├── dao/             ← Acesso a dados (ProdutoDAO, VendaDAO, ...)
├── model/           ← Entidades de negócio (Produto, Venda, Pedido, ...)
├── relatorio/       ← Geração de relatórios PDF (iTextPDF)
├── service/         ← Regras de negócio (VendaService)
├── exception/       ← Exceções customizadas
└── util/            ← Utilitários (DatabaseConnection, FormatUtil, AlertUtil, ...)
```

---

## 🗄️ Banco de Dados (SQLite)

O schema é criado **automaticamente** ao primeiro início. Tabelas:

- `produtos`, `categorias`, `marcas`, `subcategorias`
- `clientes`, `fornecedores`
- `usuarios`
- `pedidos`, `itens_pedido`
- `vendas`, `parcelas`
- `caixa`, `movimentos_caixa`
- `compras`, `itens_compra`

---

## 🧪 Testes

```bash
mvn test
```

Testes unitários com **JUnit 5**:
- `DatabaseConnectionTest` — schema, conexão, tabelas
- `ProdutoDAOTest` — CRUD completo do DAO
- `ProdutoModelTest` — regras do model (estoque, validações)
- `VendaModelTest` — regras de negócio da venda (troco, pagamento, desconto)
- `FormatUtilTest` — formatação de valores

---

## 🔧 Principais Correções (v1.0.0)

| # | Problema Original | Correção Aplicada |
|---|---|---|
| 1 | MySQL obrigatório (`localhost:3306`) | Migrado para **SQLite embutido** — zero configuração |
| 2 | `salvarPedido()` declarado 2x | Removida duplicata, método unificado |
| 3 | Botão "Pagamento" sem ação | Implementado diálogo completo de pagamento |
| 4 | DAOs com `Connection` como campo | Conexão obtida via singleton a cada operação |
| 5 | `module-info.java` incompleto | Corrigido com todos os módulos |
| 6 | Dois entry points conflitantes | Unificado em `PDVApplication.java` |
| 7 | `e.printStackTrace()` em 15+ lugares | Substituído por `LogUtil` (SLF4J/Logback) |
| 8 | Testes em pacote de produção sem JUnit | Criados testes JUnit 5 reais em `src/test` |
| 9 | NPE em `setInt(null)` no DAO | Corrigido para `setObject(null)` |
| 10 | log4j obsoleto | Migrado para SLF4J + Logback |

---

## ⌨️ Atalhos de Teclado (Tela de Venda)

| Tecla | Ação |
|-------|------|
| `Enter` (campo produto) | Busca produto |
| `Enter` (outros) | Inclui item |
| `F2` | Finalizar/Salvar venda |
| `ESC` | Cancelar pedido |
| Duplo-clique na tabela | Editar quantidade do item |
| Botão direito na tabela | Menu: editar / remover |

