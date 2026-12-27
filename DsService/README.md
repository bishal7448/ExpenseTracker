# DsService

![Python](https://img.shields.io/badge/Python-3.11-3776AB?style=flat-square&logo=python&logoColor=white)
![Flask](https://img.shields.io/badge/Flask-3.1-000000?style=flat-square&logo=flask&logoColor=white)
![LangChain](https://img.shields.io/badge/LangChain-1.x-1C3C3C?style=flat-square&logo=langchain&logoColor=white)
![Gemini](https://img.shields.io/badge/Google-Gemini-8E75B2?style=flat-square&logo=googlegemini&logoColor=white)
![Kafka](https://img.shields.io/badge/Kafka-producer-231F20?style=flat-square&logo=apachekafka&logoColor=white)
![Port](https://img.shields.io/badge/port-8080-6366F1?style=flat-square)

The data science service of [Expense Tracker](../README.md). It reads the text of a bank SMS, asks Google Gemini to pick out the expense details, and publishes the result to Kafka.

| Input | Output |
| :--- | :--- |
| `Your card was debited INR 500 at Amazon` | `{"amount": "500", "currency": "INR", "merchant": "Amazon"}` |

---

## How it works

```mermaid
flowchart LR
    SMS(["Message text"]):::client --> Flask["Flask route<br/>/v1/ds/message/"]:::python
    Flask --> Check{"Looks like<br/>a bank SMS?"}:::decision
    Check -->|"Yes"| LLM["LLMService<br/>LangChain prompt"]:::python
    Check -->|"No"| Stop["Not processed"]:::planned
    LLM <-->|"structured output"| Gemini(["Google Gemini"]):::external
    LLM --> Schema["Expense<br/>amount, merchant, currency"]:::schema
    Schema ==> Kafka[["Kafka<br/>expense_service"]]:::kafka
    Schema --> Reply(["JSON response"]):::client

    classDef client fill:#6366F1,stroke:#4338CA,color:#FFFFFF,stroke-width:2px
    classDef python fill:#2563EB,stroke:#1E3A8A,color:#FFFFFF,stroke-width:2px
    classDef decision fill:#F59E0B,stroke:#B45309,color:#1F2937,stroke-width:2px
    classDef external fill:#7C3AED,stroke:#4C1D95,color:#FFFFFF,stroke-width:2px
    classDef schema fill:#BFDBFE,stroke:#2563EB,color:#1E3A8A,stroke-width:2px
    classDef kafka fill:#DB2777,stroke:#831843,color:#FFFFFF,stroke-width:2px
    classDef planned fill:#E5E7EB,stroke:#6B7280,color:#374151,stroke-width:2px,stroke-dasharray:5 5
```

1. **Filter.** `MessageUtil` checks for one of these whole words, in any letter case: `bank`, `card`, `debit`, `spent`. This avoids paying for AI calls on unrelated messages.
2. **Extract.** `LLMService` sends the text to Gemini and asks for an answer that matches the `Expense` schema. Anything it cannot find is returned as `null`.
3. **Publish.** The result goes to the `expense_service` topic and back to the caller.

---

## API

Base URL: `http://localhost:8080`

| Method | Path | What it does |
| :---: | :--- | :--- |
| `POST` | `/v1/ds/message/` | Extract an expense from one message |

Request:

```json
{
  "message": "Your card was debited INR 500 at Amazon"
}
```

You can also send `message` as form data, or send the text itself as the raw body.

Response:

```json
{
  "amount": "500",
  "currency": "INR",
  "merchant": "Amazon"
}
```

A request with no message returns `400`.

---

## Event published

| Setting | Value |
| :--- | :--- |
| Topic | `expense_service` |
| Broker | `localhost:9092`, fixed in the code |
| Intended reader | [LedgerService](../LedgerService/README.md) |

The value is JSON text encoded a second time, so it arrives wrapped in quotes. LedgerService has a constructor that handles this; any other consumer must decode it twice.

```text
"{\"amount\":\"500\",\"merchant\":\"Amazon\",\"currency\":\"INR\"}"
```

---

## Setup

You need Python 3.11, a [Gemini API key](https://aistudio.google.com/apikey), and [Kafka running](../Jars/README.md#first-time-setup) on `localhost:9092`.

Run these from the `DsService` folder, in PowerShell.

**1. Create and activate a virtual environment**

```powershell
python -m venv dsenv
```

```powershell
.\dsenv\Scripts\Activate.ps1
```

**2. Install the packages**

```powershell
pip install flask kafka-python python-dotenv pydantic langchain-core langchain-google-genai
```

**3. Add your API key**

```powershell
Copy-Item src\.env.local src\.env
```

Open `src/.env` and set `GEMINI_API_KEY`. Git ignores this file. Never put a real key in `.env.local`, because that one is committed.

**4. Start the service**

```powershell
cd src\app
```

```powershell
python __init__.py
```

In VS Code, open the `DsService` folder and use the **Python: Run Flask Service** launch profile instead of step 4.

---

## Folder structure

```text
DsService/
├── .vscode/                     Launch profile and Python settings
└── src/
    ├── .env.local               Template for your .env file
    └── app/
        ├── __init__.py          Flask app, route and Kafka producer
        ├── config.py            Flask settings (empty for now)
        ├── schema/
        │   └── expense_schema.py    Fields the AI must return
        ├── service/
        │   ├── llm_service.py       Prompt and Gemini call
        │   └── message_service.py   Filter first, then extract
        └── utils/
            └── message_util.py      Bank SMS check
```

---

## Known limitations

- A message that is not a bank SMS returns a `500` error. The code uses the result before checking whether it is empty.
- The filter matches whole words only, so a message that says `debited` but none of the four words is skipped.
- Kafka must be reachable when the service starts, because the producer is created straight away.
- The event has no `user_id`, so an expense cannot be linked to a user yet.
- There is no `requirements.txt`, so package versions are not fixed.
- The endpoint does not check a token, and Flask runs in debug mode. Keep it on your own machine for now.
