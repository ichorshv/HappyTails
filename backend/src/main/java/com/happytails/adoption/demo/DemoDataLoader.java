package com.happytails.adoption.demo;

import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.AnimalPhoto;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.entity.ApplicationAnswers;
import com.happytails.adoption.entity.User;
import com.happytails.adoption.entity.Walk;
import com.happytails.adoption.enums.AnimalSize;
import com.happytails.adoption.enums.AnimalStatus;
import com.happytails.adoption.enums.ApplicationStatus;
import com.happytails.adoption.enums.HousingType;
import com.happytails.adoption.enums.PhotoType;
import com.happytails.adoption.enums.RequirementType;
import com.happytails.adoption.enums.Role;
import com.happytails.adoption.enums.Sex;
import com.happytails.adoption.enums.Species;
import com.happytails.adoption.repository.AnimalPhotoRepository;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationAnswersRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import com.happytails.adoption.repository.UserRepository;
import com.happytails.adoption.repository.WalkRepository;
import com.happytails.adoption.service.AnimalPhotoStorage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
public class DemoDataLoader implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

  private static final Map<String, String> PHOTOS = new LinkedHashMap<>();

  static {
    PHOTOS.put("Мира", "mira.jpg");
    PHOTOS.put("Скуби", "scooby.jpg");
    PHOTOS.put("Белинда", "belinda.jpg");
    PHOTOS.put("Джеси", "jessie.jpg");
    PHOTOS.put("Джак Спароу", "jack-sparrow.jpg");
    PHOTOS.put("Базил", "basil.jpg");
    PHOTOS.put("Бауи", "bowie.jpg");
    PHOTOS.put("Луна", "luna.jpg");
    PHOTOS.put("Мишо", "misho.jpg");
    PHOTOS.put("Пухчо", "puhcho.jpg");
    PHOTOS.put("Рекс", "rex.jpg");
    PHOTOS.put("Чарли", "charlie.jpg");
    PHOTOS.put("Тигра", "tigra.jpg");
    PHOTOS.put("Снежка", "snezhka.jpg");
    PHOTOS.put("Зара", "zara.jpg");
    PHOTOS.put("Рич", "rich.jpg");
    PHOTOS.put("Руди", "rudy.jpg");
    PHOTOS.put("Дара", "dara.jpg");
    PHOTOS.put("Лена", "lena.jpg");
    PHOTOS.put("Сивчо", "sivcho.jpg");
    PHOTOS.put("Фрак", "frak.jpg");
    PHOTOS.put("Рижко", "rizhko.jpg");
    PHOTOS.put("Шарка", "sharka.jpg");
    PHOTOS.put("Мрак", "mrak.jpg");
    PHOTOS.put("Бонбон", "bonbon.jpg");
    PHOTOS.put("Мика", "mika.jpg");
    PHOTOS.put("Пепи", "pepi.jpg");
  }

  private final UserRepository userRepository;
  private final AnimalRepository animalRepository;
  private final AnimalPhotoRepository photoRepository;
  private final AnimalPhotoStorage photoStorage;
  private final ApplicationRepository applicationRepository;
  private final ApplicationAnswersRepository answersRepository;
  private final WalkRepository walkRepository;
  private final PasswordEncoder passwordEncoder;
  private final Clock clock;

  public DemoDataLoader(
      UserRepository userRepository,
      AnimalRepository animalRepository,
      AnimalPhotoRepository photoRepository,
      AnimalPhotoStorage photoStorage,
      ApplicationRepository applicationRepository,
      ApplicationAnswersRepository answersRepository,
      WalkRepository walkRepository,
      PasswordEncoder passwordEncoder,
      Clock clock) {
    this.userRepository = userRepository;
    this.animalRepository = animalRepository;
    this.photoRepository = photoRepository;
    this.photoStorage = photoStorage;
    this.applicationRepository = applicationRepository;
    this.answersRepository = answersRepository;
    this.walkRepository = walkRepository;
    this.passwordEncoder = passwordEncoder;
    this.clock = clock;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    createUser("admin@example.com", "Admin1234", "Демо Администратор", Role.ADMIN, null, null);
    createUser("staff@example.com", "Staff1234", "Демо Служител", Role.STAFF, null, null);
    createUser(
        "maria@example.com", "Maria1234", "Мария Иванова", Role.APPLICANT, "София", "Столична");
    createUser(
        "georgi@example.com",
        "Georgi1234",
        "Георги Петров",
        Role.APPLICANT,
        "Божурище",
        "Божурище");
    createUser(
        "elena@example.com", "Elena1234", "Елена Димитрова", Role.APPLICANT, "София", "Столична");

    createAnimal(
        "Рекс",
        Species.DOG,
        30,
        AnimalSize.MEDIUM,
        "Умен и послушен мъжки с тъмна тигрова козина, който обожава да тича и да гони топка."
            + " Подходящ за активни хора, които ще му дават работа и движение всеки ден.",
        Set.of(RequirementType.YARD, RequirementType.EXPERIENCE));
    createAnimal(
        "Чарли",
        Species.DOG,
        48,
        AnimalSize.MEDIUM,
        "Спокойно и добродушно светло куче, което ходи чудесно на повод. Разбира се с деца, кучета"
            + " и котки.",
        Set.of());
    createAnimal(
        "Тигра",
        Species.CAT,
        18,
        AnimalSize.SMALL,
        "Любопитна и игрива котка, която следи всяко движение в стаята. Обича да се катери и има"
            + " нужда от играчки.",
        Set.of(RequirementType.NO_DOGS));
    createAnimal(
        "Снежка",
        Species.CAT,
        60,
        AnimalSize.SMALL,
        "Нежна и кротка котка, която обича да се протяга на слънце. Търси тих дом без малки деца.",
        Set.of(RequirementType.NO_SMALL_CHILDREN));
    createAnimal(
        "Зара",
        Species.DOG,
        24,
        AnimalSize.LARGE,
        "Енергична и любопитна млада кучка със светли, почти ледени очи. Обича да тича и да"
            + " изследва, затова има нужда от дълги разходки всеки ден и от стопанин с опит.",
        Set.of(RequirementType.YARD, RequirementType.EXPERIENCE));
    createAnimal(
        "Рич",
        Species.DOG,
        48,
        AnimalSize.LARGE,
        "Умен, силен и много верен мъжки, който държи под око всичко около себе си. С търпелив"
            + " и последователен стопанин е нежен и послушен.",
        Set.of(RequirementType.EXPERIENCE, RequirementType.NO_SMALL_CHILDREN));
    createAnimal(
        "Руди",
        Species.DOG,
        30,
        AnimalSize.MEDIUM,
        "Слаб и бърз мъжки с червеникава козина, който обожава да го чешат зад ухото."
            + " Дружелюбен е с хората и с другите кучета.",
        Set.of(RequirementType.YARD));
    createAnimal(
        "Дара",
        Species.DOG,
        72,
        AnimalSize.MEDIUM,
        "Спокойна и възпитана светла кучка, която търпеливо чака вниманието ти. Подходяща е за"
            + " по-тих дом и за хора, които осиновяват за първи път.",
        Set.of());
    createAnimal(
        "Лена",
        Species.DOG,
        36,
        AnimalSize.MEDIUM,
        "Грижовна и кротка кучка, която е отгледала малките си в приюта и сега търси дом за себе"
            + " си. Привързва се бързо към хората.",
        Set.of());
    createAnimal(
        "Сивчо",
        Species.CAT,
        84,
        AnimalSize.MEDIUM,
        "Голям, пухкав и невъзмутим сив котарак. Обича спокойните вечери, меките места и да го"
            + " гушкат. Разбира се с други котки.",
        Set.of());
    createAnimal(
        "Фрак",
        Species.CAT,
        48,
        AnimalSize.MEDIUM,
        "Общителен котарак с черно-бяла козина и вид, сякаш е с официално облекло. Посреща всеки"
            + " гост и обича да е в центъра на вниманието.",
        Set.of());
    createAnimal(
        "Рижко",
        Species.CAT,
        14,
        AnimalSize.SMALL,
        "Млад и игрив рижав котарак с много енергия. Обича да гони играчки и да се катери."
            + " Подходящ е за семейство с деца.",
        Set.of());
    createAnimal(
        "Шарка",
        Species.CAT,
        60,
        AnimalSize.SMALL,
        "Умна и независима трицветна котка с очи в два различни цвята. С времето става много"
            + " привързана към човека, на когото се довери.",
        Set.of(RequirementType.NO_SMALL_CHILDREN));
    createAnimal(
        "Мрак",
        Species.CAT,
        36,
        AnimalSize.MEDIUM,
        "Гладък тъмнокафяв котарак със зелени очи и спокоен характер. Обича да спи в меко легло и да"
            + " наблюдава света от прозореца.",
        Set.of());
    createAnimal(
        "Бонбон",
        Species.CAT,
        30,
        AnimalSize.SMALL,
        "Кремава котка със сини очи и нежен характер. Обича да е близо до хората и да мърка в"
            + " скута. Предпочита дом без кучета.",
        Set.of(RequirementType.NO_DOGS));
    createAnimal(
        "Мика",
        Species.CAT,
        4,
        AnimalSize.SMALL,
        "Малко и любопитно котенце със светла козина и тъмни лапички. Играе си с всичко, което"
            + " се движи, и бързо свиква с новите хора.",
        Set.of());
    createAnimal(
        "Пепи",
        Species.CAT,
        72,
        AnimalSize.SMALL,
        "Сребристосива котка със спокоен характер, която не обича шума и суетата. Търси тих дом,"
            + " в който да има свое място.",
        Set.of(RequirementType.NO_SMALL_CHILDREN));

    DemoAnimalProfiles.BY_NAME.forEach(this::completeProfile);
    PHOTOS.forEach(this::addPhotoIfMissing);

    createApplication("maria@example.com", "Мира", ApplicationStatus.YOUR_TURN, 5);
    createApplication("georgi@example.com", "Мира", ApplicationStatus.WAITING, 4);
    createApplication("elena@example.com", "Мира", ApplicationStatus.WAITING, 3);
    createApplication("georgi@example.com", "Скуби", ApplicationStatus.WALK_SCHEDULED, 6);
    createApplication("elena@example.com", "Скуби", ApplicationStatus.WAITING, 2);
    createApplication("maria@example.com", "Бауи", ApplicationStatus.APPROVED, 10);
    createApplication("elena@example.com", "Пухчо", ApplicationStatus.COMPLETED, 30);
    createApplication("georgi@example.com", "Луна", ApplicationStatus.REJECTED, 12);
    createApplication("maria@example.com", "Луна", ApplicationStatus.WITHDRAWN, 14);
    createApplication("elena@example.com", "Белинда", ApplicationStatus.EXPIRED, 9);

    createBusyShelter();
  }

  private void createBusyShelter() {
    createApplicant("ivan.kolev@example.com", "Иван Колев", true);
    createApplicant("petya.stoyanova@example.com", "Петя Стоянова", true);
    createApplicant("nikolay.hristov@example.com", "Николай Христов", false);
    createApplicant("desislava.angelova@example.com", "Десислава Ангелова", true);
    createApplicant("stoyan.markov@example.com", "Стоян Марков", true);
    createApplicant("radka.petrova@example.com", "Радка Петрова", false);
    createApplicant("vesela.georgieva@example.com", "Весела Георгиева", true);
    createApplicant("tihomir.donev@example.com", "Тихомир Донев", true);
    createApplicant("boris.iliev@example.com", "Борис Илиев", true);
    createApplicant("galya.mihaylova@example.com", "Галя Михайлова", false);
    createApplicant("martin.todorov@example.com", "Мартин Тодоров", true);
    createApplicant("ralitsa.vasileva@example.com", "Ралица Василева", true);
    createApplicant("lachezar.nikolov@example.com", "Лъчезар Николов", false);
    createApplicant("plamena.dimitrova@example.com", "Пламена Димитрова", true);

    createDraft(
        "Тоби",
        Species.DOG,
        Sex.MALE,
        8,
        AnimalSize.MEDIUM,
        "Игриво младо куче, прието преди седмица. Още се уточняват ваксините и снимките.");
    createDraft(
        "Нала",
        Species.CAT,
        Sex.FEMALE,
        5,
        AnimalSize.SMALL,
        "Малка рижа котка, намерена в двора на приюта. Чака преглед при ветеринаря.");
    createDraft(
        "Хуго",
        Species.DOG,
        Sex.MALE,
        36,
        AnimalSize.LARGE,
        "Голямо спокойно куче, предадено от стопанин. Описанието се довършва.");
    createDraft(
        "Мисти",
        Species.CAT,
        Sex.FEMALE,
        14,
        AnimalSize.SMALL,
        "Сива котка със зелени очи. Очакват се снимки преди публикуване.");

    createApplication("ivan.kolev@example.com", "Рекс", ApplicationStatus.YOUR_TURN, 8, 44);
    createApplication("petya.stoyanova@example.com", "Рекс", ApplicationStatus.WAITING, 6);
    createApplication("nikolay.hristov@example.com", "Рекс", ApplicationStatus.WAITING, 4);

    createWalkApplication("desislava.angelova@example.com", "Джеси", 9, -1, 14);
    createApplication("stoyan.markov@example.com", "Джеси", ApplicationStatus.WAITING, 5);

    createWalkApplication("radka.petrova@example.com", "Джак Спароу", 10, -2, 12);
    createApplication("vesela.georgieva@example.com", "Джак Спароу", ApplicationStatus.WAITING, 7);
    createApplication("tihomir.donev@example.com", "Джак Спароу", ApplicationStatus.WAITING, 3);

    createWalkApplication("boris.iliev@example.com", "Базил", 6, 1, 11);
    createApplication("galya.mihaylova@example.com", "Базил", ApplicationStatus.WAITING, 2);

    createApplication("martin.todorov@example.com", "Зара", ApplicationStatus.YOUR_TURN, 7, 20);
    createApplication("ralitsa.vasileva@example.com", "Зара", ApplicationStatus.WAITING, 3);

    createApplication("ivan.kolev@example.com", "Рич", ApplicationStatus.YOUR_TURN, 5, 4);

    createApplication("petya.stoyanova@example.com", "Дара", ApplicationStatus.APPROVED, 12);
    createApplication("nikolay.hristov@example.com", "Дара", ApplicationStatus.WAITING, 5);

    createApplication("desislava.angelova@example.com", "Фрак", ApplicationStatus.APPROVED, 11);

    createWalkApplication("stoyan.markov@example.com", "Рижко", 4, 3, 13);

    createWalkApplication("radka.petrova@example.com", "Шарка", 6, 2, 15);
    createApplication("boris.iliev@example.com", "Шарка", ApplicationStatus.WAITING, 2);

    createApplication("ralitsa.vasileva@example.com", "Мрак", ApplicationStatus.YOUR_TURN, 9, 30);
    createApplication("martin.todorov@example.com", "Мрак", ApplicationStatus.WAITING, 6);
    createApplication("lachezar.nikolov@example.com", "Мрак", ApplicationStatus.WAITING, 4);
    createApplication("plamena.dimitrova@example.com", "Мрак", ApplicationStatus.WAITING, 1);

    createApplication("tihomir.donev@example.com", "Мика", ApplicationStatus.REJECTED, 15);
    createApplication("vesela.georgieva@example.com", "Мика", ApplicationStatus.WITHDRAWN, 13);
    createApplication("galya.mihaylova@example.com", "Мишо", ApplicationStatus.EXPIRED, 11);
  }

  private void createApplicant(String email, String fullName, boolean sofia) {
    createUser(
        email,
        "Demo1234",
        fullName,
        Role.APPLICANT,
        sofia ? "София" : "Божурище",
        sofia ? "Столична" : "Божурище");
  }

  private void createDraft(
      String name, Species species, Sex sex, int ageMonths, AnimalSize size, String description) {
    if (findAnimal(name).isPresent()) {
      return;
    }
    Animal animal =
        new Animal(
            name,
            species,
            ageMonths,
            size,
            description,
            ageMonths >= 3,
            false,
            null,
            Set.of(),
            clock.instant());
    animal.setSex(sex);
    animalRepository.save(animal);
    log.info("Demo data: created draft {}", name);
  }

  private void createWalkApplication(
      String applicantEmail, String animalName, int daysAgo, int workingDaysFromToday, int hour) {
    createApplication(
        applicantEmail,
        animalName,
        ApplicationStatus.WALK_SCHEDULED,
        daysAgo,
        workingSlot(workingDaysFromToday, hour),
        Duration.ofHours(48));
  }

  private void createApplication(
      String applicantEmail,
      String animalName,
      ApplicationStatus status,
      int daysAgo,
      int turnHoursLeft) {
    createApplication(
        applicantEmail,
        animalName,
        status,
        daysAgo,
        nextWorkingDayAtEleven(),
        Duration.ofHours(turnHoursLeft));
  }

  private Instant nextWorkingDayAtEleven() {
    ZoneId zone = ZoneId.of("Europe/Sofia");
    return nextWorkingDay(LocalDate.now(clock.withZone(zone)))
        .atTime(LocalTime.of(11, 0))
        .atZone(zone)
        .toInstant();
  }

  private Instant workingSlot(int workingDaysFromToday, int hour) {
    ZoneId zone = ZoneId.of("Europe/Sofia");
    return workingDayFrom(LocalDate.now(clock.withZone(zone)), workingDaysFromToday)
        .atTime(LocalTime.of(hour, 0))
        .atZone(zone)
        .toInstant();
  }

  private void createUser(
      String email, String password, String fullName, Role role, String city, String municipality) {
    if (userRepository.existsByEmail(email)) {
      return;
    }
    User user = new User(email, passwordEncoder.encode(password), fullName, role, clock.instant());
    if (city != null) {
      user.setLocation(city, municipality);
    }
    userRepository.save(user);
    log.info("Demo data: created {} account {}", role, email);
  }

  private void createAnimal(
      String name,
      Species species,
      int ageMonths,
      AnimalSize size,
      String description,
      Set<RequirementType> requirements) {
    if (findAnimal(name).isPresent()) {
      return;
    }
    Animal animal =
        new Animal(
            name,
            species,
            ageMonths,
            size,
            description,
            true,
            ageMonths >= 6,
            null,
            requirements,
            clock.instant());
    animal.changeStatus(AnimalStatus.AVAILABLE);
    animalRepository.save(animal);
    log.info("Demo data: created animal {}", name);
  }

  private void completeProfile(String name, DemoAnimalProfiles.Profile profile) {
    Optional<Animal> found = findAnimal(name);
    if (found.isEmpty()) {
      return;
    }
    Animal animal = found.get();
    boolean needsSex = animal.getSex() == null;
    boolean needsStory = !animal.getDescription().contains(profile.more());
    if (!needsSex && !needsStory) {
      return;
    }
    animal.update(
        animal.getName(),
        animal.getSpecies(),
        needsSex ? profile.sex() : animal.getSex(),
        animal.getAgeMonths(),
        animal.getSize(),
        needsStory ? animal.getDescription() + "\n\n" + profile.more() : animal.getDescription(),
        animal.isVaccinated(),
        animal.isNeutered(),
        animal.getMedicalNotes(),
        Set.copyOf(animal.getRequirements()));
    log.info("Demo data: completed profile of {}", name);
  }

  private void addPhotoIfMissing(String animalName, String photoFile) {
    Optional<Animal> animal = findAnimal(animalName);
    if (animal.isEmpty()) {
      return;
    }
    removePhotosWithoutFile(animal.get());
    if (photoRepository.countByAnimal_Id(animal.get().getId()) > 0) {
      return;
    }
    byte[] bytes;
    try {
      bytes = new ClassPathResource("demo/photos/" + photoFile).getContentAsByteArray();
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read demo photo " + photoFile, e);
    }
    String fileName = photoStorage.save(bytes, PhotoType.JPEG.getExtension());
    photoRepository.save(
        new AnimalPhoto(
            animal.get(), fileName, PhotoType.JPEG.getContentType(), 0, clock.instant()));
    log.info("Demo data: added photo to {}", animalName);
  }

  private void removePhotosWithoutFile(Animal animal) {
    for (AnimalPhoto photo :
        photoRepository.findByAnimal_IdOrderBySortOrderAscIdAsc(animal.getId())) {
      if (!photoStorage.exists(photo.getFileName())) {
        photoRepository.delete(photo);
        log.info("Demo data: removed photo of {} without a file", animal.getName());
      }
    }
  }

  private Optional<Animal> findAnimal(String name) {
    return animalRepository.findAll().stream().filter(a -> a.getName().equals(name)).findFirst();
  }

  private void createApplication(
      String applicantEmail, String animalName, ApplicationStatus status, int daysAgo) {
    createApplication(
        applicantEmail,
        animalName,
        status,
        daysAgo,
        nextWorkingDayAtEleven(),
        Duration.ofHours(48));
  }

  private void createApplication(
      String applicantEmail,
      String animalName,
      ApplicationStatus status,
      int daysAgo,
      Instant walkStart,
      Duration turnLeft) {
    Optional<User> applicant = userRepository.findByEmail(applicantEmail);
    Optional<Animal> animal = findAnimal(animalName);
    if (applicant.isEmpty() || animal.isEmpty()) {
      return;
    }
    Long applicantId = applicant.get().getId();
    Long animalId = animal.get().getId();
    boolean exists =
        applicationRepository.findAll().stream()
            .anyMatch(
                a -> a.getApplicantId().equals(applicantId) && a.getAnimalId().equals(animalId));
    if (exists) {
      return;
    }

    Instant now = clock.instant();
    boolean sofia = "Столична".equals(applicant.get().getMunicipality());
    Application application =
        new Application(
            applicantId,
            animalId,
            sofia ? "ул. Витоша 15" : "ул. Христо Ботев 3",
            applicant.get().getCity(),
            applicant.get().getMunicipality(),
            now.minus(Duration.ofDays(daysAgo)));
    if (sofia) {
      application.setLocation(42.6900, 23.3200, 1.2);
    } else {
      application.setLocation(42.7550, 23.0470, 23.4);
    }
    application.setStatus(status);
    if (status == ApplicationStatus.YOUR_TURN) {
      application.setTurnDeadline(now.plus(turnLeft));
    }
    if (status == ApplicationStatus.REJECTED) {
      application.setRejectionReason("Кучето има нужда от двор, а кандидатът живее в апартамент.");
    }
    application = applicationRepository.save(application);

    answersRepository.save(
        new ApplicationAnswers(
            application,
            HousingType.HOUSE,
            true,
            false,
            false,
            false,
            true,
            4,
            "Имам къща с двор и опит с животни. Искам да дам дом на "
                + animalName
                + " и време за разходки всеки ден."));

    if (status == ApplicationStatus.WALK_SCHEDULED) {
      walkRepository.save(
          new Walk(
              application.getId(),
              animalId,
              applicantId,
              walkStart,
              walkStart.plus(Duration.ofHours(1)),
              now));
    }
    if (status == ApplicationStatus.APPROVED
        && animal.get().getStatus() == AnimalStatus.AVAILABLE) {
      animal.get().changeStatus(AnimalStatus.RESERVED);
    }
    log.info("Demo data: created {} application {} -> {}", status, applicantEmail, animalName);
  }

  static LocalDate nextWorkingDay(LocalDate today) {
    return workingDayFrom(today, 1);
  }

  static LocalDate workingDayFrom(LocalDate today, int workingDays) {
    int step = workingDays < 0 ? -1 : 1;
    LocalDate day = today;
    for (int left = Math.abs(workingDays); left > 0; ) {
      day = day.plusDays(step);
      if (day.getDayOfWeek() != DayOfWeek.SATURDAY && day.getDayOfWeek() != DayOfWeek.SUNDAY) {
        left--;
      }
    }
    return day;
  }
}
