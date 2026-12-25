import 'package:flutter/material.dart';
import 'api.dart';
import 'sign_in_screen.dart';

class GroupsScreen extends StatefulWidget {
  const GroupsScreen({super.key, required this.api});
  final Api api;

  @override
  State<GroupsScreen> createState() => _GroupsScreenState();
}

class _GroupsScreenState extends State<GroupsScreen> {
  late final Future<List<dynamic>> _groups = widget.api.groups();

  void _signOut() {
    widget.api.signOut();
    Navigator.of(context).pushReplacement(
        MaterialPageRoute(builder: (_) => SignInScreen(api: widget.api)));
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('My groups'), actions: [
        IconButton(onPressed: _signOut, icon: const Icon(Icons.logout), tooltip: 'Sign out'),
      ]),
      body: FutureBuilder<List<dynamic>>(
        future: _groups,
        builder: (context, snapshot) {
          if (snapshot.hasError) return Center(child: Text('${snapshot.error}'));
          if (!snapshot.hasData) return const Center(child: CircularProgressIndicator());
          final groups = snapshot.data!;
          if (groups.isEmpty) return const Center(child: Text('No groups yet'));
          return ListView(children: [
            for (final g in groups)
              ListTile(title: Text(g['groupName']), subtitle: Text('${g['currency']} • ${g['role']}')),
          ]);
        },
      ),
    );
  }
}
