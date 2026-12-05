enum AppRole {
  student('Estudiante'),
  teacher('Docente'),
  tutor('Tutor'),
  admin('Administrador');

  const AppRole(this.label);

  final String label;

  String get apiName => switch (this) {
    AppRole.student => 'ESTUDIANTE',
    AppRole.teacher => 'DOCENTE',
    AppRole.tutor => 'TUTOR',
    AppRole.admin => 'ADMIN',
  };

  factory AppRole.fromApi(Object? value) => switch (value) {
    'ESTUDIANTE' => AppRole.student,
    'DOCENTE' => AppRole.teacher,
    'TUTOR' => AppRole.tutor,
    'ADMIN' => AppRole.admin,
    _ => throw const FormatException('Rol desconocido'),
  };
}

class AccessProfile {
  const AccessProfile({
    required this.uid,
    required this.role,
    this.fullName = '',
  });

  factory AccessProfile.fromJson(Map<String, dynamic> json) {
    final uid = json['uid'];
    final fullName = json['fullName'] ?? json['displayName'];
    if (uid is! String || uid.isEmpty || json['emailVerified'] != true) {
      throw const FormatException('Identidad inválida');
    }
    return AccessProfile(
      uid: uid,
      role: AppRole.fromApi(json['rol']),
      fullName: fullName is String ? fullName.trim() : '',
    );
  }

  final String uid;
  final AppRole role;
  final String fullName;
}

enum TaskState {
  pending('Pendiente'),
  overdue('Vencida'),
  submitted('Entregada'),
  submittedLate('Entregada tarde'),
  graded('Calificada');

  const TaskState(this.label);

  final String label;
}

class StudentTask {
  const StudentTask({
    required this.id,
    required this.title,
    required this.description,
    required this.courseName,
    required this.dueDate,
    required this.submissionStatus,
    required this.graded,
  });

  factory StudentTask.fromJson(Map<String, dynamic> json) {
    final id = json['id'];
    final title = json['title'];
    final description = json['description'];
    final courseName = json['courseName'];
    final dateText = json['dueDate'];
    final submissionStatus = json['submissionStatus'];
    final graded = json['graded'];
    if (id is! int ||
        title is! String ||
        (description != null && description is! String) ||
        courseName is! String ||
        dateText is! String ||
        (submissionStatus != null && submissionStatus is! String) ||
        (graded != null && graded is! bool)) {
      throw const FormatException('Tarea inválida');
    }
    final dueDate = DateTime.tryParse(dateText);
    if (dueDate == null ||
        !RegExp(r'^\d{4}-\d{2}-\d{2}$').hasMatch(dateText) ||
        dueDate.toIso8601String().split('T').first != dateText) {
      throw const FormatException('Fecha de entrega inválida');
    }
    return StudentTask(
      id: id,
      title: title,
      description: description as String? ?? '',
      courseName: courseName,
      dueDate: dueDate,
      submissionStatus: submissionStatus as String?,
      graded: graded == true,
    );
  }

  final int id;
  final String title;
  final String description;
  final String courseName;
  final DateTime dueDate;
  final String? submissionStatus;
  final bool graded;

  TaskState stateOn(DateTime today) {
    if (graded) return TaskState.graded;
    if (submissionStatus == 'ENTREGADA_TARDE') return TaskState.submittedLate;
    if (submissionStatus == 'ENTREGADA') return TaskState.submitted;
    final day = DateTime(today.year, today.month, today.day);
    return dueDate.isBefore(day) ? TaskState.overdue : TaskState.pending;
  }
}
