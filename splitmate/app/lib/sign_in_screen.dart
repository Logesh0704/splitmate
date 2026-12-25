import 'package:flutter/material.dart';
import 'api.dart';
import 'groups_screen.dart';

// "Stateful" means the screen holds values that change, such as the loading flag.
class SignInScreen extends StatefulWidget {
  const SignInScreen({super.key, required this.api});
  final Api api;

  @override
  State<SignInScreen> createState() => _SignInScreenState();
}

class _SignInScreenState extends State<SignInScreen> {
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _isNew = false;
  bool _busy = false;
  String? _error;

  Future<void> _submit() async {
    // setState tells Flutter to redraw the screen.
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await widget.api.authenticate(_email.text.trim(), _password.text, isNew: _isNew);
      if (!mounted) return;
      Navigator.of(context).pushReplacement(
          MaterialPageRoute(builder: (_) => GroupsScreen(api: widget.api)));
    } catch (e) {
      if (mounted) setState(() => _error = '$e');
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('SplitMate')),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 360),
          child: ListView(
            padding: const EdgeInsets.all(24),
            shrinkWrap: true,
            children: [
              TextField(controller: _email, decoration: const InputDecoration(labelText: 'Email')),
              TextField(
                  controller: _password,
                  obscureText: true,
                  decoration: const InputDecoration(labelText: 'Password')),
              const SizedBox(height: 16),
              if (_error != null) Text(_error!, style: const TextStyle(color: Colors.red)),
              FilledButton(
                  onPressed: _busy ? null : _submit,
                  child: Text(_isNew ? 'Create account' : 'Sign in')),
              TextButton(
                  onPressed: _busy ? null : () => setState(() => _isNew = !_isNew),
                  child: Text(_isNew ? 'I have an account' : 'Create an account')),
            ],
          ),
        ),
      ),
    );
  }
}
