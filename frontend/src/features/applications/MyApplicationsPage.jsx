import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { fetchAnimalDetails } from "../animals/api";
import { SPECIES, SIZE, formatAge } from "../animals/labels";
import { fetchMyApplications, withdrawApplication } from "./api";

const STATUS_LABELS = {
  SUBMITTED: "В процес на разглеждане",
  WAITING: "В изчакване",
  YOUR_TURN: "Мой ред",
  WALK_SCHEDULED: "Запазена разходка",
  APPROVED: "Одобрено",
  COMPLETED: "Завършено",
  REJECTED: "Отхвърлено",
  WITHDRAWN: "Оттеглено",
  EXPIRED: "Изтекъл срок",
};

const STATUS_STYLES = {
  SUBMITTED: "bg-mint text-deep",
  WAITING: "bg-brand-100 text-brand-700",
  YOUR_TURN: "bg-mint text-leaf",
  WALK_SCHEDULED: "bg-mint text-teal",
  APPROVED: "bg-mint text-leaf",
  COMPLETED: "bg-mint text-leaf",
  REJECTED: "bg-coral/15 text-danger",
  WITHDRAWN: "bg-paper text-deep/60",
  EXPIRED: "bg-coral/15 text-danger",
};

const FILTERS = [
  { id: "ALL", label: "Всички" },
  { id: "ACTIVE", label: "Активни" },
  { id: "YOUR_TURN", label: "Мой ред" },
  { id: "APPROVED", label: "Одобрени" },
  { id: "COMPLETED", label: "Завършени" },
  { id: "WITHDRAWN", label: "Оттеглени" },
];

const ACTIVE_STATUSES = ["SUBMITTED", "WAITING", "YOUR_TURN", "WALK_SCHEDULED"];

const WITHDRAWABLE_STATUSES = ["SUBMITTED", "WAITING", "YOUR_TURN"];

const CARD = "rounded-[28px] border border-white/80 bg-white/85 shadow-soft";

function matchesFilter(application, filter) {
  if (filter === "ALL") return true;
  if (filter === "ACTIVE") {
    return ACTIVE_STATUSES.includes(application.status);
  }
  return application.status === filter;
}

function formatDate(value) {
  if (!value) return "—";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "—";

  return date.toLocaleDateString("bg-BG");
}

function getDeadlineTime(deadline) {
  if (!deadline) return null;

  const time = new Date(deadline).getTime();

  return Number.isFinite(time) ? time : null;
}

function formatRemaining(deadline, now) {
  const end = getDeadlineTime(deadline);

  if (end === null) return null;

  const remaining = Math.max(0, end - now);

  if (remaining === 0) return "Срокът е изтекъл";

  const days = Math.floor(remaining / 86400000);
  const hours = Math.floor((remaining % 86400000) / 3600000);
  const minutes = Math.floor((remaining % 3600000) / 60000);
  const seconds = Math.floor((remaining % 60000) / 1000);

  return `${days} д ${hours} ч ${minutes} мин ${seconds} сек`;
}

function getAnimalInfo(animal) {
  if (!animal) return [];

  const items = [];

  if (animal.species && SPECIES[animal.species]) {
    items.push(SPECIES[animal.species]);
  }

  if (typeof animal.ageMonths === "number") {
    items.push(formatAge(animal.ageMonths));
  }

  if (animal.size && SIZE[animal.size]) {
    items.push(SIZE[animal.size]);
  }

  return items;
}

function StatusBadge({ status }) {
  return (
    <span
      className={`inline-flex min-h-9 items-center rounded-pill px-4 py-2 font-sans text-sm font-bold ${
        STATUS_STYLES[status] ?? "bg-paper text-deep"
      }`}
    >
      {STATUS_LABELS[status] ?? status}
    </span>
  );
}

function AnimalPhoto({ animal, name }) {
  const photo = animal?.photos?.[0];

  return (
    <div className="h-36 w-full shrink-0 overflow-hidden rounded-[24px] border border-white/80 bg-linear-to-br from-mint to-peach/40 sm:w-40 lg:h-40 lg:w-40">
      {photo ? (
        <img
          src={photo}
          alt={name}
          loading="lazy"
          className="size-full object-cover"
        />
      ) : (
        <div className="flex size-full items-center justify-center">
          <span aria-hidden="true" className="text-5xl text-teal/40">
            🐾
          </span>
        </div>
      )}
    </div>
  );
}

function ApplicationCard({ application, animal, now, onWithdraw }) {
  const status = application.status;
  const name = application.animalName ?? animal?.name ?? "Животно";
  const facts = getAnimalInfo(animal);

  const deadlineTime = getDeadlineTime(application.deadline);
  const deadlineExpired = deadlineTime !== null && deadlineTime <= now;

  const canBook = status === "YOUR_TURN" && !deadlineExpired;

  const canWithdraw = WITHDRAWABLE_STATUSES.includes(status);

  const cardHighlight =
    status === "YOUR_TURN"
      ? "bg-linear-to-r from-mint/65 via-white/90 to-mint/40"
      : "bg-white/85";

  return (
    <article
      className={`rounded-[28px] border border-white/80 p-4 shadow-soft transition-shadow hover:shadow-lg sm:p-5 lg:p-6 ${cardHighlight}`}
    >
      <div className="flex flex-col gap-5 lg:flex-row lg:items-center">
        {/* Left: animal information */}
        <div className="flex min-w-0 flex-1 flex-col gap-4 sm:flex-row sm:items-center">
          <AnimalPhoto animal={animal} name={name} />

          <div className="min-w-0 flex-1">
            <h2 className="text-2xl font-extrabold text-deep">{name}</h2>

            <p className="mt-1 font-sans text-xs text-deep/50">
              Заявление #{application.id}
            </p>

            {facts.length > 0 && (
              <div className="mt-3 flex flex-wrap items-center gap-2">
                {facts.map((fact) => (
                  <span
                    key={fact}
                    className="rounded-pill bg-mint/70 px-3 py-1 font-sans text-xs font-semibold text-deep"
                  >
                    {fact}
                  </span>
                ))}
              </div>
            )}

            <p className="mt-3 font-sans text-sm text-deep/65">
              Подадена на: {formatDate(application.submittedAt)}
            </p>

            <Link
              to={`/animals/${application.animalId}`}
              className="mt-3 inline-flex min-h-11 items-center font-sans text-sm font-bold text-teal hover:underline"
            >
              Виж животното →
            </Link>
          </div>
        </div>

        {/* Middle: status and queue */}
        <div className="flex min-w-0 flex-1 flex-col gap-3 border-t border-deep/10 pt-5 lg:border-t-0 lg:border-l lg:py-2 lg:pl-6">
          <div>
            <StatusBadge status={status} />
          </div>

          {status === "SUBMITTED" && (
            <p className="font-sans text-sm text-deep/70">
              Заявлението ти се разглежда от екипа на приюта.
            </p>
          )}

          {status === "WAITING" && (
            <div className="flex flex-col gap-2">
              <p className="font-sans text-sm text-deep/70">
                Има други кандидати преди теб.
              </p>

              <div className="self-start rounded-[18px] bg-mint/60 px-5 py-3">
                <p className="font-sans text-xs text-deep/60">
                  Позиция в опашката
                </p>

                <p className="mt-1 text-2xl font-extrabold text-deep">
                  {application.queuePosition > 0
                    ? `№ ${application.queuePosition}`
                    : "Обновява се"}
                </p>
              </div>
            </div>
          )}

          {status === "YOUR_TURN" && (
            <>
              <p className="font-sans text-base font-bold text-deep">
                Дойде твоят ред!
              </p>

              <p className="font-sans text-sm text-deep/70">
                Можеш да запазиш час за опознавателна среща.
              </p>

              {deadlineTime !== null && (
                <div className="self-start rounded-[18px] bg-white/75 px-5 py-3">
                  <p className="font-sans text-xs text-deep/65">
                    Оставащо време
                  </p>

                  <p
                    className={`mt-1 font-sans text-lg font-extrabold ${
                      deadlineExpired ? "text-danger" : "text-deep"
                    }`}
                  >
                    {formatRemaining(application.deadline, now)}
                  </p>
                </div>
              )}

              {deadlineTime === null && (
                <p className="font-sans text-xs text-deep/60">
                  Крайният срок не е посочен.
                </p>
              )}
            </>
          )}

          {status === "WALK_SCHEDULED" && (
            <p className="font-sans text-sm text-deep/70">
              Имаш запазена разходка. Можеш да видиш подробностите в „Моите
              разходки“.
            </p>
          )}

          {status === "APPROVED" && (
            <p className="font-sans text-sm text-deep/70">
              Заявлението ти е одобрено от приюта.
            </p>
          )}

          {status === "COMPLETED" && (
            <p className="font-sans text-sm text-deep/70">
              Процесът по осиновяване е завършен.
            </p>
          )}

          {status === "REJECTED" && (
            <p className="font-sans text-sm text-deep/70">
              Заявлението не е одобрено.
            </p>
          )}

          {status === "WITHDRAWN" && (
            <p className="font-sans text-sm text-deep/70">
              Това заявление е оттеглено.
            </p>
          )}

          {status === "EXPIRED" && (
            <p className="font-sans text-sm text-deep/70">
              Срокът за действие на заявлението е изтекъл.
            </p>
          )}
        </div>

        {/* Right: actions */}
        <div className="flex w-full shrink-0 flex-col gap-3 border-t border-deep/10 pt-5 lg:w-48 lg:border-t-0 lg:pt-0">
          {canBook && (
            <Link
              to={`/walks/book?animalId=${application.animalId}&applicationId=${application.id}`}
              className="flex min-h-11 items-center justify-center rounded-pill bg-teal px-5 py-3 text-center font-sans text-sm font-bold text-white shadow-soft transition hover:bg-deep"
            >
              Запази час
            </Link>
          )}

          {status === "YOUR_TURN" && deadlineExpired && (
            <p className="font-sans text-sm font-semibold text-danger">
              Срокът за запазване на час е изтекъл.
            </p>
          )}

          {status === "WALK_SCHEDULED" && (
            <Link
              to="/walks/my"
              className="flex min-h-11 items-center justify-center rounded-pill bg-mint px-5 py-3 text-center font-sans text-sm font-bold text-deep shadow-soft transition hover:bg-mint/70"
            >
              Моите разходки
            </Link>
          )}

          {canWithdraw && (
            <button
              type="button"
              onClick={() => onWithdraw(application)}
              className="min-h-11 cursor-pointer rounded-pill border border-deep/15 bg-white/80 px-5 py-3 font-sans text-sm font-bold text-deep shadow-sm transition hover:border-coral hover:text-danger"
            >
              Оттегли заявката
            </button>
          )}
        </div>
      </div>
    </article>
  );
}

function WithdrawDialog({
  application,
  withdrawing,
  error,
  onCancel,
  onConfirm,
}) {
  const cancelRef = useRef(null);

  useEffect(() => {
    cancelRef.current?.focus();

    function handleKeyDown(event) {
      if (event.key === "Escape" && !withdrawing) {
        onCancel();
      }

      if (event.key === "Tab") {
        const controls = Array.from(
          document.querySelectorAll(
            "[data-withdraw-dialog] button:not(:disabled)",
          ),
        );

        if (controls.length === 0) return;

        const first = controls[0];
        const last = controls[controls.length - 1];

        if (event.shiftKey && document.activeElement === first) {
          event.preventDefault();
          last.focus();
        } else if (!event.shiftKey && document.activeElement === last) {
          event.preventDefault();
          first.focus();
        }
      }
    }

    document.addEventListener("keydown", handleKeyDown);

    return () => {
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [onCancel, withdrawing]);

  return (
    <div className="fixed inset-0 z-[100] flex items-center justify-center bg-deep/55 p-4">
      <div
        data-withdraw-dialog
        role="dialog"
        aria-modal="true"
        aria-labelledby="withdraw-title"
        aria-describedby="withdraw-description"
        className="w-full max-w-md rounded-[28px] border border-white/80 bg-white p-7 shadow-soft"
      >
        <h2 id="withdraw-title" className="text-2xl font-extrabold text-deep">
          Оттегляне на заявление
        </h2>

        <p
          id="withdraw-description"
          className="mt-4 font-sans text-base leading-relaxed text-deep/75"
        >
          Сигурен ли си, че искаш да оттеглиш заявлението си за{" "}
          <strong>{application.animalName ?? "това животно"}</strong>?
        </p>

        <p className="mt-3 font-sans text-sm text-danger">
          След оттеглянето няма да участваш в опашката с това заявление.
        </p>

        {error && (
          <p
            role="alert"
            className="mt-4 font-sans text-sm font-bold text-danger"
          >
            {error}
          </p>
        )}

        <div className="mt-7 flex flex-col gap-3 sm:flex-row">
          <button
            ref={cancelRef}
            type="button"
            disabled={withdrawing}
            onClick={onCancel}
            className="min-h-11 flex-1 cursor-pointer rounded-pill bg-mint px-5 font-sans font-bold text-deep disabled:opacity-50"
          >
            Отказ
          </button>

          <button
            type="button"
            disabled={withdrawing}
            onClick={onConfirm}
            className="min-h-11 flex-1 cursor-pointer rounded-pill bg-coral px-5 font-sans font-bold text-white hover:bg-danger disabled:opacity-50"
          >
            {withdrawing ? "Оттегляне..." : "Да, оттегли"}
          </button>
        </div>
      </div>
    </div>
  );
}

export default function MyApplicationsPage() {
  const [applications, setApplications] = useState([]);
  const [animals, setAnimals] = useState({});

  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");

  const [activeFilter, setActiveFilter] = useState("ALL");
  const [now, setNow] = useState(() => Date.now());

  const [withdrawTarget, setWithdrawTarget] = useState(null);
  const [withdrawing, setWithdrawing] = useState(false);
  const [withdrawError, setWithdrawError] = useState("");
  const [notice, setNotice] = useState("");

  // Load the applications on page opening.
  useEffect(() => {
    let active = true;

    fetchMyApplications()
      .then((data) => {
        if (active) {
          setApplications(Array.isArray(data) ? data : []);
        }
      })
      .catch(() => {
        if (active) {
          setError("Не успяхме да заредим заявленията.");
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, []);

  // Fetch details for each distinct animal.
  useEffect(() => {
    const ids = [
      ...new Set(applications.map((application) => application.animalId)),
    ].filter((id) => id != null);

    if (ids.length === 0) return;

    let active = true;

    Promise.all(
      ids.map(async (id) => {
        try {
          const animal = await fetchAnimalDetails(id);
          return [id, animal];
        } catch {
          return [id, null];
        }
      }),
    ).then((entries) => {
      if (active) {
        setAnimals(Object.fromEntries(entries));
      }
    });

    return () => {
      active = false;
    };
  }, [applications]);

  // Live countdown.
  useEffect(() => {
    const interval = setInterval(() => {
      setNow(Date.now());
    }, 1000);

    return () => clearInterval(interval);
  }, []);

  async function refreshApplications() {
    if (refreshing) return;

    setRefreshing(true);
    setError("");

    try {
      const data = await fetchMyApplications();
      setApplications(Array.isArray(data) ? data : []);
      setNow(Date.now());
    } catch {
      setError("Не успяхме да обновим заявленията.");
    } finally {
      setRefreshing(false);
    }
  }

  function openWithdrawDialog(application) {
    setWithdrawError("");
    setNotice("");
    setWithdrawTarget(application);
  }

  function closeWithdrawDialog() {
    if (withdrawing) return;

    setWithdrawTarget(null);
    setWithdrawError("");
  }

  async function confirmWithdraw() {
    if (!withdrawTarget || withdrawing) return;

    setWithdrawing(true);
    setWithdrawError("");

    try {
      await withdrawApplication(withdrawTarget.id);

      setApplications((current) =>
        current.map((application) =>
          application.id === withdrawTarget.id
            ? {
                ...application,
                status: "WITHDRAWN",
                queuePosition: 0,
                deadline: null,
              }
            : application,
        ),
      );

      setWithdrawTarget(null);
      setNotice("Заявлението беше успешно оттеглено.");
    } catch {
      setWithdrawError("Не успяхме да оттеглим заявлението. Опитай отново.");
    } finally {
      setWithdrawing(false);
    }
  }

  const filteredApplications = applications.filter((application) =>
    matchesFilter(application, activeFilter),
  );

  function countForFilter(filter) {
    return applications.filter((application) =>
      matchesFilter(application, filter),
    ).length;
  }

  return (
    <section className="mx-auto w-full max-w-6xl pb-20">
      {/* Heading */}
      <div className="mb-8">
        <p className="mb-2 font-sans text-sm font-bold uppercase tracking-wider text-teal">
          МОЯТ ПРОФИЛ
        </p>

        <h1 className="text-4xl font-extrabold text-deep md:text-5xl">
          Моите заявления
        </h1>

        <p className="mt-3 max-w-3xl font-sans text-base text-deep/70">
          Тук можеш да следиш статуса на подадените от теб заявления за
          осиновяване, мястото си в опашката и следващите стъпки.
        </p>
      </div>

      {/* Notification */}
      {notice && (
        <div
          role="status"
          className="mb-6 flex items-center justify-between gap-4 rounded-[20px] bg-mint px-5 py-4 font-sans text-sm font-semibold text-deep"
        >
          <span>{notice}</span>

          <button
            type="button"
            onClick={() => setNotice("")}
            aria-label="Затвори известието"
            className="min-h-11 cursor-pointer px-3"
          >
            ✕
          </button>
        </div>
      )}

      {/* Error */}
      {error && (
        <div
          role="alert"
          className="mb-6 rounded-[20px] bg-coral/15 px-5 py-4 font-sans text-sm font-semibold text-danger"
        >
          {error}
        </div>
      )}

      {/* Loading */}
      {loading && (
        <div aria-busy="true" className={`${CARD} p-10 text-center`}>
          <p className="font-sans text-deep/70">Зареждане на заявленията...</p>
        </div>
      )}

      {/* Empty list */}
      {!loading && applications.length === 0 && (
        <div className={`${CARD} p-8 text-center md:p-12`}>
          <div className="mb-5 text-5xl" aria-hidden="true">
            🐾
          </div>

          <h2 className="text-2xl font-extrabold text-deep">
            Все още нямаш заявления
          </h2>

          <p className="mt-3 font-sans text-deep/70">
            Разгледай животните в приюта и открий своя нов приятел.
          </p>

          <Link
            to="/animals"
            className="mt-6 inline-flex min-h-11 items-center justify-center rounded-pill bg-teal px-8 font-sans font-bold text-white shadow-soft hover:bg-deep"
          >
            Разгледай животните
          </Link>

          {error && (
            <button
              type="button"
              onClick={refreshApplications}
              disabled={refreshing}
              className="mx-auto mt-4 block min-h-11 cursor-pointer font-sans font-bold text-teal disabled:opacity-50"
            >
              Опитай отново
            </button>
          )}
        </div>
      )}

      {!loading && applications.length > 0 && (
        <>
          {/* Filters and refresh */}
          <div className="mb-7 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
            <div className="flex flex-wrap gap-2 rounded-[24px] border border-white/70 bg-white/70 p-2 shadow-soft">
              {FILTERS.map((filter) => (
                <button
                  key={filter.id}
                  type="button"
                  aria-pressed={activeFilter === filter.id}
                  onClick={() => setActiveFilter(filter.id)}
                  className={`min-h-11 cursor-pointer rounded-pill px-4 py-2 font-sans text-sm font-bold transition ${
                    activeFilter === filter.id
                      ? "bg-teal text-white shadow-sm"
                      : "border border-deep/10 bg-white/80 text-deep hover:bg-mint"
                  }`}
                >
                  {filter.label} ({countForFilter(filter.id)})
                </button>
              ))}
            </div>

            <button
              type="button"
              onClick={refreshApplications}
              disabled={refreshing}
              className="min-h-11 shrink-0 cursor-pointer self-start rounded-pill border border-white/70 bg-white/85 px-5 font-sans text-sm font-bold text-deep shadow-soft transition hover:bg-mint disabled:opacity-50"
            >
              {refreshing ? "Обновяване..." : "↻ Обнови"}
            </button>
          </div>

          {/* Cards */}
          <div className="space-y-5">
            {filteredApplications.map((application) => (
              <ApplicationCard
                key={application.id}
                application={application}
                animal={animals[application.animalId]}
                now={now}
                onWithdraw={openWithdrawDialog}
              />
            ))}

            {filteredApplications.length === 0 && (
              <div className={`${CARD} p-10 text-center`}>
                <p className="font-sans font-semibold text-deep">
                  Нямаш заявления с този статус.
                </p>

                <button
                  type="button"
                  onClick={() => setActiveFilter("ALL")}
                  className="mt-4 min-h-11 cursor-pointer font-sans font-bold text-teal hover:underline"
                >
                  Покажи всички
                </button>
              </div>
            )}
          </div>
        </>
      )}

      {/* Confirmation modal */}
      {withdrawTarget && (
        <WithdrawDialog
          application={withdrawTarget}
          withdrawing={withdrawing}
          error={withdrawError}
          onCancel={closeWithdrawDialog}
          onConfirm={confirmWithdraw}
        />
      )}
    </section>
  );
}
